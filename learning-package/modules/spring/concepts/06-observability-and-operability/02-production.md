# Observability and Operability — Production Issues

---

## Issue Type 1: High Latency Alert With No Trace to Explain It

**Symptoms:** p95 latency alert fires. Logs show requests completing but slowly. No clear error messages. Engineers spend 2 hours checking every subsystem manually.

**How to Identify:**
- Check if distributed tracing is configured and enabled.
- Check if the trace exporter is actually sending data (check OTel collector logs).
- Check if sampling rate is `0` or very low — traces are generated but never exported.

**Debug Steps:**
1. Verify trace export: check OTel collector metrics for `otelcol_receiver_accepted_spans`.
2. Check sampling rate in `management.tracing.sampling.probability`.
3. Add a test trace: manually create an `Observation` and verify it appears in the backend (Jaeger, Tempo).
4. Check if `micrometer-tracing-bridge-otel` AND an exporter dependency are both present.

**Fix / Mitigation:**
```yaml
management:
  tracing:
    sampling:
      probability: 0.1    # 10% in prod; set to 1.0 temporarily during incident investigation
  otlp:
    tracing:
      endpoint: http://otel-collector:4318/v1/traces
```
```xml
<!-- Both required: bridge + exporter -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-otlp</artifactId>
</dependency>
```

---

## Issue Type 2: Metrics Cardinality Explosion Crashing Prometheus

**Symptoms:** Prometheus OOM kills. `too many time series` errors. `/actuator/prometheus` endpoint is very slow. A recent deploy added a new timer.

**How to Identify:**
- Check `prometheus_tsdb_symbol_table_size_bytes` — a sudden increase indicates cardinality explosion.
- Search recently added `@Timed` tags or `meterRegistry.timer(...)` calls for high-cardinality values.
- Look for `userId`, `orderId`, `requestId`, `sessionId` as metric tags.

**Debug Steps:**
1. Query Prometheus: `count({__name__=~".+"}) by (__name__)` — find the metric with the most series.
2. Cross-reference with recent deploys to identify which service introduced it.
3. Check the Micrometer `MeterFilter` — there should be a deny list for unknown high-cardinality tags.

**Fix / Mitigation:**
```java
// BAD: tagging with high-cardinality values
meterRegistry.timer("order.processing",
    "orderId", order.getId(),     // NEVER — one series per order
    "userId", order.getUserId()   // NEVER — one series per user
).record(duration);

// GOOD: only low-cardinality tags
meterRegistry.timer("order.processing",
    "currency", order.getCurrency(),   // dozens of values
    "channel", order.getChannel()      // 3-5 values: WEB, MOBILE, API
).record(duration);

// Add a global MeterFilter to reject unknown tags
@Bean
public MeterFilter cardinalityLimitFilter() {
    return MeterFilter.maximumAllowableMetrics(10000);  // hard cap
}
```

---

## Issue Type 3: Structured Logs Not Showing Request Context

**Symptoms:** Every log line looks the same — no `requestId`, no `userId`, no `endpoint`. During an incident, there is no way to correlate log lines to a specific request. Triage requires manually cross-referencing timestamps.

**How to Identify:**
- Check recent logs: do they include `requestId`? If not, MDC is not being set.
- Check if `RequestCorrelationFilter` exists and is registered as a bean.
- Check if log format is JSON (structured) or plain text.

**Debug Steps:**
1. Search for `MDC.put` in the codebase. If absent, implement the filter.
2. Check Logback/Log4j2 config: the pattern must include `%X{requestId}` or use JSON layout.
3. Check filter ordering: the MDC filter must run before any logging happens (`Ordered.HIGHEST_PRECEDENCE`).

**Fix / Mitigation:**
```xml
<!-- logback-spring.xml: structured JSON logging -->
<configuration>
  <appender name="JSON" class="ch.qos.logback.core.ConsoleAppender">
    <encoder class="net.logstash.logback.encoder.LogstashEncoder">
      <includeMdcKeyName>requestId</includeMdcKeyName>
      <includeMdcKeyName>userId</includeMdcKeyName>
      <includeMdcKeyName>endpoint</includeMdcKeyName>
    </encoder>
  </appender>
  <root level="WARN">
    <appender-ref ref="JSON"/>
  </root>
</configuration>
```
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                                    FilterChain chain) throws IOException, ServletException {
        String id = Optional.ofNullable(req.getHeader("X-Request-Id"))
            .orElse(UUID.randomUUID().toString());
        MDC.put("requestId", id);
        res.setHeader("X-Request-Id", id);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.clear();
        }
    }
}
```

---

## Issue Type 4: Health Endpoint Showing UP When Service Is Broken

**Symptoms:** Kubernetes routes traffic to a pod. Pod always returns `200 /actuator/health`. But the service is not processing requests correctly — DB is unreachable, or a required external service is down.

**How to Identify:**
- Check `management.endpoint.health.show-components` — if `never`, individual component statuses are hidden.
- Check if a custom `HealthIndicator` exists for critical dependencies.
- Check if `spring-boot-starter-actuator` includes auto-configured health checks (DB, Redis, Kafka are auto-included).

**Debug Steps:**
1. Hit `/actuator/health` with `management.endpoint.health.show-details=always` in staging.
2. Check DB component: `spring.datasource.hikari.connection-test-query` validation.
3. Check if a critical external service has no health indicator.

**Fix / Mitigation:**
```yaml
management:
  endpoint:
    health:
      show-details: always        # in staging; in prod expose only to internal network
      show-components: always
  health:
    db:
      enabled: true
    diskspace:
      enabled: true
```
```java
@Component
public class PaymentGatewayHealthIndicator implements ReactiveHealthIndicator {

    private final WebClient paymentWebClient;

    @Override
    public Mono<Health> health() {
        return paymentWebClient.get().uri("/health")
            .retrieve()
            .toBodilessEntity()
            .map(r -> r.getStatusCode().is2xxSuccessful() ? Health.up().build()
                    : Health.down().withDetail("status", r.getStatusCode()).build())
            .onErrorResume(ex -> Mono.just(
                Health.down(ex).withDetail("reason", "ping failed").build()));
    }
}
```

---

## Issue Type 5: Alert Fatigue — Too Many Non-Actionable Alerts

**Symptoms:** On-call engineers ignore alerts. Multiple pages per night. Most alerts resolve themselves. Real incidents are missed because alerted engineers have become desensitised.

**How to Identify:**
- Count alerts per day — if >20 per day with low action rate, alerting strategy is wrong.
- Check if alerts are on raw error rate (noisy) vs SLO burn rate (meaningful).
- Check if every microservice has the same alert thresholds regardless of criticality.

**Debug Steps:**
1. Audit alert rules: which ones fire more than twice/week but require no action?
2. Check if there is a silencing policy for known maintenance windows.
3. Identify services that truly need paging vs services where degradation is acceptable (non-critical).

**Fix / Mitigation:**
```yaml
# Prometheus: SLO burn-rate alerts (replace raw error-rate alerts)
# Fast burn: consuming error budget 14x faster than allowed in last 5m + 1h
# Slow burn: consuming budget 3x faster in last 30m + 6h
groups:
  - name: checkout.slo
    rules:
      - alert: CheckoutFastBurn
        expr: |
          (
            rate(http_server_requests_seconds_count{job="checkout",outcome="SERVER_ERROR"}[5m])
            /
            rate(http_server_requests_seconds_count{job="checkout"}[5m])
          ) > (14 * 0.001)   # 14x the 0.1% error budget rate
        for: 2m
        labels:
          severity: page
        annotations:
          summary: "Checkout fast-burn SLO alert — burning error budget 14x"
          runbook: "https://wiki.example.com/runbooks/checkout-slo"
```
