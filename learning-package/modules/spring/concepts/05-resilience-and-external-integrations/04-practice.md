# Resilience and External Integrations — Practice Problems

## Problem 1: Add Circuit Breaker + Timeout

### Problem Statement
A dependency call occasionally hangs, causing request pile-up.

### Expected Approach Hint
- Add `@TimeLimiter` and `@CircuitBreaker` around call.
- Provide safe fallback.

### Acceptance Criteria
- Slow dependency no longer causes thread exhaustion.
- Circuit breaker transitions visible in metrics.
- Fallback response is explicit and safe.

---

## Problem 2: Retry Policy Design

### Problem Statement
Current retries trigger on all failures, including 4xx errors.

### Expected Approach Hint
- Retry only transient exceptions.
- Configure bounded attempts with exponential backoff + jitter.

### Acceptance Criteria
- 4xx errors are not retried.
- Retry storm risk is reduced under load.
- Retry metrics expose success-with-retry vs failure-with-retry.

---

## Problem 3: Bulkhead Isolation

### Problem Statement
One slow integration consumes all worker threads and affects unrelated endpoints.

### Expected Approach Hint
- Isolate integration with bulkhead/thread pool.
- Tune max concurrent calls from observed traffic.

### Acceptance Criteria
- Slow integration no longer degrades unrelated endpoints.
- Bulkhead full scenario is handled gracefully.
- Metrics and alerting include bulkhead saturation.

---

## Problem 4: Fallback Observability

### Problem Statement
Fallbacks work, but no one knows when service is degraded.

### Expected Approach Hint
- Add fallback counters and warning logs.
- Alert on fallback activation rate.

### Acceptance Criteria
- Fallback activation is measurable.
- Alert triggers when fallback rate crosses threshold.
- Runbook references degraded-mode handling.

---

## Problem 5: Resilience Policy by Dependency Criticality

### Problem Statement
All dependencies currently use one generic timeout/retry policy.

### Expected Approach Hint
- Classify dependencies as critical, enrichment, non-critical.
- Define per-class timeout/retry/breaker strategy.

### Acceptance Criteria
- Policy matrix documented and implemented.
- Critical path has stricter budgets.
- Non-critical dependencies fail fast with graceful degradation.
