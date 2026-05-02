# Practice Problems: Third-Party Library Architecture Choices

## Coverage Goal
Demonstrate library knowledge across API, resilience, data, messaging, observability, security, and testing.

For every answer include:
1. Primary library choice
2. Two alternatives and why they were not selected
3. Operational risks and mitigation
4. Minimal integration plan (team rollout)

## Problem 1: Downstream Instability
A dependency API intermittently fails and causes thread-pool starvation.

Tasks:
1. Propose Resilience4j policy stack (timeout, retry, circuit breaker, bulkhead).
2. Define thresholds and monitoring metrics.
3. Explain idempotency considerations for retries.

Also evaluate: WebClient retry filters vs Feign interceptor strategy.

## Problem 2: Integration Test Drift
Local tests pass with mocks, production fails due to DB and Kafka behavior.

Tasks:
1. Design a Testcontainers-based integration strategy.
2. Identify what should stay mocked vs real.
3. Balance build time vs confidence.

Also evaluate: Pact vs WireMock for contract confidence.

## Problem 3: API Contract Drift
Controllers and docs diverge, clients break unexpectedly.

Tasks:
1. Use springdoc-openapi to generate contract.
2. Add CI checks to prevent undocumented changes.
3. Introduce consumer-driven contract testing.

Also evaluate: JSON schema validation strategy for runtime payload safety.

## Problem 4: Observability Gaps
Incidents require 2 hours to identify root cause.

Tasks:
1. Add Micrometer metrics and OpenTelemetry traces.
2. Define golden signals and dashboard set.
3. Create alerting thresholds and runbook links.

Also evaluate: log schema standards and high-cardinality tag risks.

## Problem 5: Caching Strategy at Scale
Read-heavy endpoint suffers 600ms latency and DB saturation.

Tasks:
1. Choose between Caffeine-only, Redis-only, or layered cache.
2. Design invalidation strategy and stale data tolerance.
3. Define cache observability metrics.

## Problem 6: Messaging Reliability
Order events are occasionally duplicated and sometimes delayed.

Tasks:
1. Choose messaging stack (Kafka or RabbitMQ) and justify.
2. Define idempotency strategy for consumers.
3. Design DLQ and replay workflow.

## Problem 7: Security Hardening
Service exposes JWT-protected APIs and handles PII.

Tasks:
1. Select JWT and cryptography libraries for token verification.
2. Add output encoding/log redaction strategy.
3. Define key-rotation and clock-skew handling approach.

## Problem 8: Database Query Strategy
Complex reporting query is slow and hard to maintain in JPA.

Tasks:
1. Choose JPA Criteria, QueryDSL, jOOQ, or MyBatis and justify.
2. Show migration plan from current implementation.
3. Define regression test strategy for SQL behavior.
