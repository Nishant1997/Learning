# Production Design Walkthrough Template

Use this template in design review meetings.

## 1. Problem and Constraints
- What business problem is solved?
- Throughput, latency, consistency, and compliance constraints.

## 2. Domain Model and Responsibilities
- Core entities, value objects, and invariants.
- Ownership boundaries and mutation rules.

## 3. Critical Flows
- Main success path sequence.
- Failure path sequences with expected outcomes.

## 4. Runtime Concerns
- Concurrency strategy.
- Transaction and persistence boundaries.
- Performance hotspots and mitigations.

## 5. Reliability and Security
- Retry, timeout, fallback, idempotency strategy.
- Authorization and sensitive data handling.

## 6. Test and Operability Plan
- Unit, integration, and contract tests.
- Metrics, logging, tracing hooks.
- Rollout strategy and rollback triggers.

## 7. Risks and Alternatives
- Top 3 technical risks.
- Alternative designs considered and rejected.
