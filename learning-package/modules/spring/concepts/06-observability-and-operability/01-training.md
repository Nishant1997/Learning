# Observability and Operability — Training

## What Is This

Observability is the ability to understand a system's internal state from its external outputs (logs, metrics, traces). Spring Boot Actuator provides health endpoints and metrics HTTP endpoints. Micrometer is the metrics facade. Spring Boot 3 integrates with OpenTelemetry via the Micrometer Tracing bridge for distributed traces. Structured logging with Logback/Log4j2 provides searchable events.

---

## Where and Why to Use

| Situation | Tool |
|---|---|
| Expose health and readiness for Kubernetes | Actuator `/actuator/health` |
| Track request latency and error rate | Micrometer `Timer`, `Counter` |
| Trace requests across services | Micrometer Tracing + OTLP exporter |
| Add `requestId` to all log lines | MDC filter |
| Instrument a business operation | Micrometer `Observation` API |
| SLO burn-rate alerting | Prometheus + Alertmanager |

---

## Syntax at a Glance

| Annotation / Class | Purpose |
|---|---|
| `@Timed("metric.name")` | Times method execution and registers a Timer |
| `@Counted("metric.name")` | Counts method invocations |
| `MeterRegistry` | Central registry for creating and registering meters |
| `Timer` | Records count + duration + histogram |
| `Counter` | Monotonically increasing event count |
| `Gauge` | Snapshot of a current value |
| `Observation` | Unified instrumentation point (metric + trace + log) |
| `ObservationRegistry` | Registry for creating `Observation` instances |
| `MDC.put(key, value)` | Add context to all log lines on current thread |
| `@SpanTag` | Adds a tag to the current trace span |
| `HealthIndicator` | Interface for custom health checks |
| `management.tracing.sampling.probability` | Sampling rate (0.0 – 1.0) |

---

## Code Examples

### A. Custom Timer around a business operation
```java
@Service
public class OrderService {

    private final MeterRegistry meterRegistry;
    private final OrderRepository orderRepository;

    public Order createOrder(CreateOrderRequest request) {
        return Timer.builder("orders.create")
            .tag("currency", request.currency())
            .register(meterRegistry)
            .record(() -> {
                Order order = Order.from(request);
                return orderRepository.save(order);
            });
    }
}
```

### B. MDC filter for request-scoped correlation
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        String requestId = Optional.ofNullable(request.getHeader("X-Request-Id"))
            .orElse(UUID.randomUUID().toString());
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-Id", requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.clear();  // always clear to avoid thread-local leaks in thread pools
        }
    }
}
```

### C. Custom health indicator
```java
@Component
public class PaymentGatewayHealthIndicator implements HealthIndicator {

    private final PaymentClient paymentClient;

    @Override
    public Health health() {
        try {
            boolean up = paymentClient.ping();
            return up ? Health.up().build() : Health.down().withDetail("reason", "ping failed").build();
        } catch (Exception ex) {
            return Health.down(ex).build();
        }
    }
}
```

### D. Observation API (metric + trace in one call)
```java
@Service
public class InventoryService {

    private final ObservationRegistry observationRegistry;

    public int getStock(String productId) {
        return Observation.createNotStarted("inventory.stock.lookup", observationRegistry)
            .lowCardinalityKeyValue("product.category", resolveCategory(productId))
            .observe(() -> inventoryRepository.findStock(productId));
    }
}
```

### E. Distributed tracing configuration
```yaml
management:
  tracing:
    sampling:
      probability: 1.0   # 100% in dev; use 0.05-0.1 in production
  otlp:
    tracing:
      endpoint: http://otel-collector:4318/v1/traces
```

---

## Problems It Solves

1. **Blind production incidents** — without metrics and traces, the only signal is "it's slow" with no way to narrow down where. Traces show exactly which span is slow.
2. **Slow triage from noisy logs** — unstructured logs cannot be queried. Structured JSON logs with `requestId` and `outcome` let you search for all log lines for one request in 10 seconds.
3. **No health visibility for Kubernetes** — without `/actuator/health`, Kubernetes cannot distinguish a running pod from a broken one and routes traffic to down instances.
4. **Metrics cardinality explosion** — unguarded tags (e.g. `userId`) create millions of time-series. Low-cardinality tag discipline prevents this.
5. **Silent degradation** — without SLO burn-rate alerts, you only know your service is failing when users complain. Burn-rate alerts catch degradation before SLO is breached.

---

## Methods and APIs

**MeterRegistry (micrometer-core)**
- `registry.timer("name", tags...)` — create/get a Timer
- `registry.counter("name", tags...)` — create/get a Counter
- `registry.gauge("name", obj, func)` — create a Gauge pulling value from an object
- `Timer.record(Supplier<T>)` — wrap and time a block

**Observation API (micrometer-observation)**
- `Observation.createNotStarted(name, registry)`
- `.lowCardinalityKeyValue(key, value)` — metrics-safe tag
- `.highCardinalityKeyValue(key, value)` — trace-only tag (not exported to metrics)
- `.observe(Supplier<T>)` — execute and record

**MDC (org.slf4j.MDC)**
- `MDC.put(key, value)` — add to context
- `MDC.get(key)` — read from context
- `MDC.clear()` — clear (must call in `finally`)
- `MDC.getCopyOfContextMap()` — snapshot for passing to async threads

---

## Best Practices

1. **Use `lowCardinalityKeyValue` for metrics tags** — high-cardinality keys (userId, requestId) must only be `highCardinalityKeyValue` — they go to traces, not metrics.
2. **Always clear MDC in `finally`** — thread pools reuse threads; un-cleared MDC bleeds into the next request.
3. **Define SLOs before alerting on symptoms** — alert on SLO burn rate (fast burn last 5m + slow burn last 30m), not on raw error rate. This gives meaningful signal.
4. **Log at WARN/ERROR in production only** — DEBUG/INFO logs are too noisy and expensive. Add structured contextual fields to WARN/ERROR logs instead.
5. **One canonical service dashboard** — four golden signals (latency, traffic, errors, saturation) + dependency health + error budget. Shared across on-call rotation.

---

## Gotchas and Pitfalls

1. **MDC lost in `@Async` threads** — the default `ThreadPoolTaskExecutor` does not copy MDC. Wrap with a `TaskDecorator` that calls `MDC.setContextMap()`.
2. **`@Timed` not working** — it requires a `TimedAspect` bean to be registered. Spring Boot auto-configures it only if `spring-boot-actuator` is on the classpath.
3. **High cardinality metrics** — tagging a Timer with `userId` or `orderId` creates one time-series per user. Prometheus will reject pushes above the cardinality limit.
4. **Missing sampling dependency** — distributed traces require both `micrometer-tracing-bridge-otel` and an exporter (`opentelemetry-exporter-otlp` or `zipkin`). Missing either means traces are created locally but never exported.
5. **Health indicator throws exceptions** — if a `HealthIndicator` throws an uncaught exception, the `/actuator/health` endpoint returns 500 instead of `DOWN`. Always catch exceptions inside `health()`.

---

## Recall Drills

1. Write an MDC filter that adds `requestId` to all log lines and clears it after the request.
2. Explain the difference between a Counter, Gauge, and Timer.
3. Explain why high-cardinality tags break metrics backends.
4. Explain what the Observation API does that plain `Timer.record()` does not.
5. Write the YAML to configure OTLP trace export with 10% sampling.

---

## References

- Micrometer Docs: https://micrometer.io/docs
- Spring Boot Actuator: https://docs.spring.io/spring-boot/reference/actuator/index.html
- Micrometer Tracing: https://micrometer.io/docs/tracing
- OpenTelemetry Java: https://opentelemetry.io/docs/languages/java/
