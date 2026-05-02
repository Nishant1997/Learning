# Interview-Style Scenarios: Spring Backend Libraries

## Scenario 1: Build a Reliable Payment Endpoint
Design stack and flow for:
- request validation
- JSON parsing
- downstream provider calls
- retry/circuit breaker
- metrics and tracing
- idempotency

Deliverables:
- architecture flow
- library set
- error model

## Scenario 2: Modernize Legacy Monolith Integration Layer
Current issues:
- manual JSON parsing
- SQL scripts run manually
- no API docs
- flaky tests

Deliverables:
- phased library adoption plan
- migration risk controls
- team training priorities

## Scenario 3: Incident Deep Dive
Symptoms:
- p99 latency spike
- occasional duplicate orders
- incomplete logs

Deliverables:
- likely root causes
- immediate mitigations
- long-term library/tooling improvements
