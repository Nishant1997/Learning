# Third-Party Libraries for Spring Backend - Production

## Scenario 1: Downstream Provider Outage
Symptoms:
- Thread pools blocked
- Request timeouts spike

Library stack:
- Resilience4j + OpenFeign

Playbook:
1. Add timeout and retry caps
2. Open circuit on failure-rate threshold
3. Add fallback behavior for degraded mode

## Scenario 2: Schema Drift in CI/CD
Symptoms:
- Startup failure after deploy
- SQL mismatch between environments

Library stack:
- Flyway

Playbook:
1. Version all schema changes
2. Add backward-compatible migration sequencing
3. Validate migration in staging before prod

## Scenario 3: Incident With No Visibility
Symptoms:
- Hard to identify slow dependency
- Logs not connected across services

Library stack:
- Micrometer + OpenTelemetry + structured logging

Playbook:
1. Emit latency and error metrics by endpoint/dependency
2. Propagate trace IDs across services
3. Ensure log lines include trace/request IDs

## Scenario 4: False Confidence in Tests
Symptoms:
- Unit tests pass
- Prod fails due to real DB/network behavior

Library stack:
- Testcontainers + WireMock

Playbook:
1. Run integration tests with real infrastructure containers
2. Stub unstable third-party APIs
3. Add contract checks for response formats

## Production Readiness Checklist
- Libraries are selected intentionally, not by trend.
- Every reliability library has explicit thresholds and alerts.
- Every observability tool has dashboards and actionable alarms.
- Test stack includes real dependencies for critical flows.
