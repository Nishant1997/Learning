# Library Quick Reference - Production

## Incident Playbook Mapping

## Scenario 1: Provider Outage Causes Cascading Failures
Use:
- OpenFeign + Resilience4j + Micrometer
Actions:
1. Add timeout and retry caps.
2. Enable circuit breaker with fallback.
3. Alert on breaker-open and error-rate spikes.

## Scenario 2: Breaking API Change Reaches Clients
Use:
- Jackson + springdoc-openapi + contract tests
Actions:
1. Add new fields additively.
2. Document schema change in OpenAPI.
3. Validate old/new payload compatibility in CI.

## Scenario 3: DB Schema Rollout Breaks Startup
Use:
- Flyway + Testcontainers
Actions:
1. Add migration script with rollback plan.
2. Run integration test against real Postgres container.
3. Validate migration order before production deploy.

## Scenario 4: Incident Debugging Takes Too Long
Use:
- Micrometer + OpenTelemetry + structured logs
Actions:
1. Add trace IDs in logs.
2. Add p95/p99 latency metrics by endpoint.
3. Build trace-to-log dashboard links.

## Production Readiness Checklist
- Each critical dependency call has resilience policy.
- API contracts are versioned and documented.
- DB changes are migration-first.
- Metrics/traces/logs are correlated and alertable.
- Integration tests use realistic dependencies for critical flows.
