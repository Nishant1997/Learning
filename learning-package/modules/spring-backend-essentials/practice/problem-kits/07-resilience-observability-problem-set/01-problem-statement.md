# Practice Problem Set: Resilience and Observability

## Problem 1: Retry Storm Prevention

### Problem Statement
Downstream payment provider slows down. Upstream retries amplify traffic and the whole system degrades.

### Constraints
- 12k req/sec
- p95 target under 400ms
- Must avoid retry storms

### You Must Use
- Resilience strategy with retry + circuit breaker + timeout + bulkhead
- Safe retry rules for idempotent endpoints only

### Tasks
1. Define policy thresholds.
2. Define fallback behavior.
3. Define alerts and SLO metrics.

### Expected Output
- Policy configuration plan
- Fallback decision tree
- Alert thresholds

---

## Problem 2: Missing Traceability During Incident

### Problem Statement
Incidents take hours because logs, traces, and metrics are not correlated.

### Constraints
- 20 services
- Mixed sync/async communication
- Must support root-cause in under 30 minutes

### You Must Use
- Correlation/request ID strategy
- Metrics + tracing + structured logs

### Tasks
1. Define mandatory fields in logs.
2. Define key metrics and tags.
3. Define core spans and propagation boundaries.

### Expected Output
- Logging schema
- Golden-signal dashboard blueprint
- Trace propagation checklist

---

## Problem 3: Timeout Budget Design

### Problem Statement
API timeout is 5s but internal call chain has 4 downstream dependencies causing cascading timeouts.

### Constraints
- End-to-end budget must be under 1.5s
- 4 sequential remote calls
- Existing clients depend on endpoint

### You Must Use
- Timeout budget allocation
- Graceful degradation

### Tasks
1. Allocate timeout budgets per dependency.
2. Decide which calls are optional and can degrade.
3. Define observable timeout error taxonomy.

### Expected Output
- Timeout budget table
- Degradation strategy
- Error code mapping

---

## Problem 4: Circuit Breaker Tuning Validation

### Problem Statement
Circuit breaker is configured but either opens too frequently or too late.

### Constraints
- Traffic has normal spikes
- Need stable behavior under burst + partial failures

### You Must Use
- Failure rate and slow-call thresholds
- Sliding window strategy

### Tasks
1. Propose initial threshold values.
2. Define load test scenarios to validate settings.
3. Define iterative tuning process.

### Expected Output
- Initial config proposal
- Test plan
- Tuning playbook
