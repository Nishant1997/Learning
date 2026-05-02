# Solution 05: Observability and Incident Response

## Problem Restatement
Improve cross-service traceability, remove noisy alerts, and shorten incident triage time.

## Assumptions
1. Micrometer + OpenTelemetry/Zipkin stack.
2. Logs are centralized and searchable.
3. SLOs exist for core user journeys.

## Use Cases
1. Multi-service request failures where logs cannot be stitched without a correlation id.
2. Alert fatigue where teams ignore noisy signals and miss user-impacting incidents.
3. Slow triage cycles where lack of trace boundaries delays root-cause isolation.

## Solution Design
1. Correlation strategy:
- Accept `X-Request-Id`; generate one if missing.
- Propagate request id through outbound calls and logs.

2. Alert hygiene:
- Keep only SLO-related alerts and high-confidence dependency failure alerts.
- Remove infra-only noisy alerts without user impact.

3. Incident workflow:
- Alert -> dashboard -> trace -> dependency span -> fix owner.
- Every alert links to runbook.

## Coding Example
```java
@Component
class CorrelationIdFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String requestId = Optional.ofNullable(req.getHeader("X-Request-Id"))
                .orElse(UUID.randomUUID().toString());
        MDC.put("requestId", requestId);
        res.setHeader("X-Request-Id", requestId);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove("requestId");
        }
    }
}

@Component
class ApiMetrics {
    private final Timer checkoutTimer;

    ApiMetrics(MeterRegistry registry) {
        this.checkoutTimer = Timer.builder("checkout.latency")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);
    }

    <T> T timeCheckout(Supplier<T> supplier) {
        return checkoutTimer.record(supplier::get);
    }
}
```

## Test Strategy
1. Verify request id appears in inbound log, outbound log, and response header.
2. Validate trace spans exist for dependency boundaries.
3. Simulate dependency slowdown and confirm alert-to-runbook chain.

## Observability Blueprint
1. Golden signals:
- Latency, traffic, errors, saturation for each critical endpoint.

2. Dashboard:
- Cross-service latency waterfall.
- Error budget burn panel.

3. Alerts:
- SLO burn-rate alert (fast and slow windows).
- Dependency failure rate and latency anomalies.

## Rollout and Rollback
1. Rollout:
- Ship correlation filter first, then dashboards, then alert rules.

2. Rollback trigger:
- Telemetry pipeline cost spike >30% without incident-detection gain.

3. Rollback action:
- Reduce high-cardinality tags and sampling rate, keep correlation id intact.
