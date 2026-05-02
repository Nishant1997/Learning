# Observability and Operability — Practice Problems

## Problem 1: Structured Logging with Correlation ID

### Problem Statement
Logs are plain text and cannot be correlated per request.

### Expected Approach Hint
- Add an MDC filter that sets `requestId`.
- Emit JSON logs with key context fields.

### Acceptance Criteria
- Every request log includes `requestId`.
- Response returns same correlation ID header.
- MDC is cleared correctly to prevent cross-request leakage.

---

## Problem 2: Golden Signals Dashboard

### Problem Statement
No single dashboard exists for latency, traffic, errors, and saturation.

### Expected Approach Hint
- Use Micrometer metrics exported to Prometheus.
- Build one dashboard with endpoint-level breakdown.

### Acceptance Criteria
- Dashboard shows all four golden signals.
- Endpoint-level p95/p99 visible.
- On-call can diagnose top issue in under 10 minutes.

---

## Problem 3: Distributed Tracing Setup

### Problem Statement
Cross-service latency is hard to trace from logs alone.

### Expected Approach Hint
- Add Micrometer tracing bridge and OTLP exporter.
- Ensure context propagation across outbound calls.

### Acceptance Criteria
- One request trace spans at least two services.
- Trace IDs link logs and traces.
- Sampling strategy documented for prod.

---

## Problem 4: Custom Health Indicator

### Problem Statement
Service reports UP while critical downstream dependency is unavailable.

### Expected Approach Hint
- Implement a custom `HealthIndicator` for dependency check.
- Integrate in readiness and liveness strategy.

### Acceptance Criteria
- Dependency outage reflects in health endpoint.
- Readiness probe behavior matches deployment expectations.
- Health check latency stays within acceptable bounds.

---

## Problem 5: SLO Burn-Rate Alerting

### Problem Statement
Raw error alerts are noisy and trigger fatigue.

### Expected Approach Hint
- Define service SLO.
- Create fast-burn and slow-burn alert rules.

### Acceptance Criteria
- Burn-rate alerts trigger on meaningful degradation.
- Alert includes runbook link and ownership metadata.
- Non-actionable alerts are reduced.
