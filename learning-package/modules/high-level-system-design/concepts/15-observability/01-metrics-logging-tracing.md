# Observability — Metrics, Logging, Distributed Tracing, and the Three Pillars

---

## 1. What It Is and the Problem It Solves

In a distributed system, you cannot simply "add a print statement and re-run." When a request passes through a load balancer, API gateway, 3 microservices, a cache, and a database — and something goes wrong — how do you know which component failed, and why?

**Observability** is the ability to understand the internal state of a system by examining its external outputs (metrics, logs, traces). A system is observable when you can ask new questions about it without needing to add new instrumentation every time.

```
Without observability:
  Alert: "Checkout is slow"
  Engineer: SSH to server; grep logs; manually correlate timestamps across 4 services;
            2 hours later: "I think it was the payment service...probably"

With observability (OpenTelemetry + Prometheus + Jaeger + Structured Logs):
  Alert: "Checkout p99 latency > 3s (burn rate 14x)"
  Engineer: Open trace in Jaeger → see exact request path → span shows
            OrderService 200ms, PaymentService 2800ms (outlier)
            → Drill to PaymentService logs for that traceId → "Connection pool exhausted"
  Resolution in 15 minutes
```

---

## 2. The Three Pillars of Observability

### Pillar 1: Metrics

Numeric measurements aggregated over time. Health indicators.

```
Types:
  Counter:   monotonically increasing (http_requests_total, errors_total)
  Gauge:     point-in-time value (memory_used_bytes, active_connections)
  Histogram: distribution of values (request_duration_seconds_bucket)
  Summary:   pre-computed quantiles (request_duration_p99)

Core metric frameworks:
  RED method (for services):
    - Rate:    requests per second
    - Errors:  error rate (4xx, 5xx)
    - Duration: request latency (p50, p95, p99)

  USE method (for resources):
    - Utilization: % time resource is busy (CPU, disk I/O)
    - Saturation:  work queued waiting (request queue depth)
    - Errors:      error count for resource
```

### Prometheus + Spring Boot Metrics

```java
// Micrometer (metrics facade) + Prometheus registry
// Auto-configured in Spring Boot Actuator + micrometer-registry-prometheus

// JVM, HTTP, and system metrics auto-collected.
// Custom business metrics:
@Component
public class OrderMetrics {
    private final Counter orderCreatedCounter;
    private final Timer orderProcessingTimer;
    private final Gauge pendingOrdersGauge;

    public OrderMetrics(MeterRegistry registry, OrderRepository orderRepo) {
        this.orderCreatedCounter = Counter.builder("orders.created")
            .description("Total orders created")
            .tag("environment", "production")
            .register(registry);

        this.orderProcessingTimer = Timer.builder("orders.processing.duration")
            .description("Time to process an order")
            .percentiles(0.5, 0.95, 0.99)
            .register(registry);

        // Gauge: always reflects current state (from DB query)
        this.pendingOrdersGauge = Gauge.builder("orders.pending", orderRepo, 
            repo -> repo.countByStatus(OrderStatus.PENDING))
            .register(registry);
    }

    public void recordOrderCreated(String paymentMethod) {
        orderCreatedCounter.increment(1);  // Or with tags: add tag("payment", paymentMethod)
    }

    public <T> T recordProcessingTime(Supplier<T> operation) {
        return orderProcessingTimer.record(operation);
    }
}

// Endpoint: GET /actuator/prometheus
// Prometheus scrapes this endpoint every 15s
```

### Pillar 2: Structured Logging

Log entries should be machine-parseable JSON, not free-form text.

```
Bad log (hard to query):
  INFO 2024-09-15 14:23:01 - Order 123 placed for customer 456 amount $99.99

Good structured log (queryable, searchable):
  {
    "timestamp": "2024-09-15T14:23:01.234Z",
    "level": "INFO",
    "service": "order-service",
    "version": "1.2.3",
    "traceId": "4bf92f3577b34da6",
    "spanId": "00f067aa0ba902b7",
    "userId": "456",
    "orderId": "123",
    "event": "ORDER_CREATED",
    "amount": 99.99,
    "currency": "USD",
    "duration_ms": 45
  }

→ In Kibana/Loki: filter by traceId to see all logs for one request across all services
→ Alert on: count(level=ERROR AND service=order-service)/count(*) > threshold
```

```java
// Logback + Logstash JSON encoder
// Application code uses SLF4J with structured key-value pairs via MDC

@Slf4j
@RestController
public class OrderController {
    @PostMapping("/orders")
    public ResponseEntity<Order> createOrder(@RequestBody CreateOrderRequest request,
                                              @RequestHeader("X-Request-Id") String requestId) {
        MDC.put("orderId", null);  // Clear first
        MDC.put("requestId", requestId);
        MDC.put("userId", getCurrentUserId());

        try {
            Order order = orderService.create(request);
            MDC.put("orderId", order.getId().toString());
            log.info("Order created", StructuredArguments.kv("amount", request.getAmount()));
            return ResponseEntity.ok(order);
        } finally {
            MDC.clear();  // Always clear MDC to prevent leaking between requests
        }
    }
}

// Log levels:
// DEBUG: detailed development info (never enable in production — volume overwhelms)
// INFO:  business events (order created, payment processed)
// WARN:  recoverable issues (retried successfully, cache miss)
// ERROR: needs attention (payment failed, DB connection refused)
// Do NOT use ERROR for expected business outcomes (order not found → 404 → INFO/WARN)
```

### Pillar 3: Distributed Tracing

A trace represents the entire lifecycle of a single request across multiple services.

```
Request: POST /checkout
  │
  ├── [Span] API Gateway (2ms)
  │
  ├── [Span] Order Service (150ms total)
  │     ├── [Span] Validate inventory → Inventory Service (20ms)
  │     ├── [Span] Get customer → Customer Service (15ms)
  │     └── [Span] Save order → PostgreSQL (8ms)
  │
  └── [Span] Payment Service (2800ms ← OUTLIER)
        ├── [Span] Lookup card → DB (5ms)
        └── [Span] Charge card → Stripe API (2790ms ← ROOT CAUSE)

  TraceId: abc-123 (same across all services)
  Each service creates a new SpanId but shares the same TraceId
  Parent-child relationships build the trace tree
```

### OpenTelemetry — The Standard

```java
// OpenTelemetry SDK — vendor-neutral instrumentation
// Dependencies: opentelemetry-api, opentelemetry-sdk, opentelemetry-exporter-jaeger

@Configuration
public class TracingConfig {
    @Bean
    public OpenTelemetry openTelemetry() {
        return OpenTelemetrySdk.builder()
            .setTracerProvider(SdkTracerProvider.builder()
                .addSpanProcessor(BatchSpanProcessor.builder(
                    JaegerGrpcSpanExporter.builder()
                        .setEndpoint("http://jaeger:14250")
                        .build()
                ).build())
                .build())
            .build();
    }
}

// Manual span creation (for custom operations)
@Service
public class InventoryService {
    private final Tracer tracer = GlobalOpenTelemetry.getTracer("inventory-service");

    public boolean checkAvailability(UUID productId, int quantity) {
        Span span = tracer.spanBuilder("check-availability")
            .setAttribute("product.id", productId.toString())
            .setAttribute("quantity", quantity)
            .startSpan();
        try (Scope scope = span.makeCurrent()) {
            boolean available = inventoryRepository.isAvailable(productId, quantity);
            span.setAttribute("available", available);
            return available;
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }
}

// Spring Boot + auto-instrumentation:
// Add spring-boot-starter-actuator + micrometer-tracing-bridge-otel
// HTTP calls, DB queries, messages auto-instrumented without code changes
// Just add: -javaagent:opentelemetry-javaagent.jar to JVM args for zero-code solution
```

---

## 3. Alerting and Dashboards

### The Hierarchy of Alerts

```
Symptom-based (user-facing) — PREFERRED:
  "API error rate > 1% for 5 min" → Pages on-call
  "Checkout p99 latency > 3s"     → Pages on-call

Cause-based (internal) — useful for DIAGNOSIS, not primary alerts:
  "CPU > 90%"     → Ticket (may or may not cause user impact)
  "DB connections > 80% pool" → Ticket
  
Alert on what users experience (SLI breach), not what machines do internally.
Alert fatigue: too many low-signal alerts → engineers ignore all alerts.
```

### Grafana Dashboard Best Practices

```
Standard service dashboard (one per microservice):
  Row 1: RED Metrics (Rate, Errors, Duration)
    - Request rate (req/s) as a graph
    - Error rate % as a graph
    - p50/p95/p99 latency as a graph

  Row 2: Saturation
    - Active threads / thread pool size
    - DB connection pool utilization
    - JVM heap usage

  Row 3: Dependencies
    - Downstream service error rates
    - Cache hit/miss rate
    - Message queue consumer lag

  Row 4: Business Metrics
    - Orders created per minute
    - Payment success rate
    - Active users

Top of dashboard: SLO burn rate indicator (green/yellow/red)
```

---

## 4. Available as a Service

| Category | Tools |
|----------|-------|
| **Metrics** | Prometheus (OSS) + Grafana; Datadog; New Relic; AWS CloudWatch; Google Cloud Monitoring |
| **Logging** | ELK Stack (Elasticsearch, Logstash, Kibana); Grafana Loki + Promtail; Datadog Logs; CloudWatch Logs; Splunk |
| **Tracing** | Jaeger (OSS); Zipkin (OSS); Datadog APM; AWS X-Ray; Honeycomb; Lightstep |
| **All-in-one** | Datadog (metrics + logs + APM + dashboards); New Relic; Dynatrace |
| **Instrumentation** | OpenTelemetry (vendor-neutral SDK — export to any backend); Micrometer (metrics) |

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Cardinality explosion (metrics)** | Adding `userId` or `requestId` as a metric tag → billions of unique time series → Prometheus OOM | Only use low-cardinality labels (status, service, method, region); never use IDs as labels |
| **Log volume overwhelming pipeline** | Verbose DEBUG logging left on, or request-per-log at 10K req/s → logs ingest too expensive | Log sampling (1% of DEBUG); structured logging + retention policies; Loki label filtering |
| **Trace context not forwarded** | Service A starts span, calls Service B via HTTP, but doesn't forward `traceparent` header → broken trace | Auto-instrumentation handles this; if manual: always forward W3C `traceparent` / B3 headers |
| **Alert fatigue** | Too many low-signal alerts → on-call engineers start ignoring pages → real incidents missed | Audit alert list quarterly; remove alerts that never triggered in 3 months or always require no action; only page on user-impact alerts |
| **Observability tool unavailability** | Prometheus is down → no metrics visibility during an incident | High availability Prometheus (Thanos, Cortex); separate observability cluster from production; pre-built runbooks that don't require dashboards |

---

## 6. Interview Tradeoff Q&A

**Q: What are the three pillars of observability and how do they work together?**
> **Metrics** tell you *when* something is wrong — "error rate spiked at 14:23". **Logs** tell you *what happened* — detailed record of events with context. **Traces** tell you *where* the slowdown or error occurred across the service call chain. They chain together in an incident: your Grafana dashboard shows an error rate spike (metric alert), you click the alert to see the relevant timestamp, you search logs for that traceId (bridging metrics to logs via trace context), and you open the trace in Jaeger to see exactly which service and span caused the error. OpenTelemetry provides a unified SDK that emits all three with consistent IDs connecting them.

**Q: What is the difference between the RED and USE methods for observability?**
> **RED** (Rate, Errors, Duration) is for monitoring **services** — it answers "is this service healthy from a user's perspective?" Rate = requests/second (throughput), Errors = error rate (quality), Duration = latency (speed). Apply RED to every HTTP/gRPC service. **USE** (Utilization, Saturation, Errors) is for monitoring **resources** (CPU, memory, disk, network). Utilization = % of time the resource is busy; Saturation = how much work is queued waiting; Errors = resource-level error counts. Apply USE to infrastructure. Together: USE catches resource problems before they become user-facing; RED catches when they do become user-facing.

**Q: How would you debug a slow API endpoint in production using observability tools?**
> Start with metrics: identify the endpoint and time range from Grafana (latency spike at 14:23 for POST /checkout, p99 = 5s). Use distributed tracing: filter traces with duration > 3s for that endpoint in Jaeger. Open a slow trace — the trace tree shows checkout spans across services; the payment-service span is 4.5s (outlier). Drill to the payment-service span: logs filtered by that traceId show "connection pool exhausted: waiting 4.2s for available connection." Root cause: DB connection pool too small for traffic spike. Fix: increase pool size, or scale payment-service. Resolution verified: p99 falls back to 200ms in metrics.

**Q: What are the risks of high cardinality in metrics?**
> Cardinality = number of unique label value combinations. Each unique combination creates a separate time series in Prometheus. If you tag metrics with `userId` (millions of users) or `requestId` (billions of requests), you create millions/billions of time series. Prometheus stores time series in memory — high cardinality consumes all RAM and causes OOM (Prometheus crashes). In Datadog, high cardinality multiplies cost linearly. Rule: only use low-cardinality labels: `method` (5-10 values), `status_code` (10 values), `service` (10s), `region` (5-10). Never use IDs, UUIDs, or user emails as labels. For per-request attribution, use distributed traces (tracing is designed for high cardinality).

---

## 7. When NOT to Add More Observability

- **Don't add a metric/log/trace for every function call**: instrument at service boundaries (HTTP requests, DB queries, message publishes), not every internal method. Excessive instrumentation creates noise, overhead, and cost.
- **Don't use DEBUG log level in production**: DEBUG logging at scale (10K req/s × verbose app) generates terabytes/day. Log INFO+ in production; DEBUG only when diagnosing a specific issue with sampling.
- **Don't create dashboards no one monitors**: dashboard sprawl is real. Each team should own 1-2 dashboards for their services. More dashboards without owners = no one notices the signals.
- **Don't alert on everything, page on symptoms**: alerting on CPU > 80% pages on-call for something that may not affect users at all. Alert on user-facing SLI breaches (error rate, latency). Use lower-priority tickets for infrastructure metrics.
