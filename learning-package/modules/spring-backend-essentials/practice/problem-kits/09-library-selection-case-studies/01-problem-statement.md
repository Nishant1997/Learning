# Practice Problem Set: Library Selection Case Studies

## Instructions
For each case:
1. Pick primary library set.
2. List two alternatives and rejection reasons.
3. Provide rollout plan and risk mitigation.

---

## Case 1: High-throughput Read API
- Heavy reads, occasional stale data acceptable.
- DB cannot handle current load.

Decide cache stack and invalidation strategy.

## Case 2: Partner Integration With Frequent Contract Changes
- External API changes fields unexpectedly.
- Frequent payload variations.

Decide JSON + client + contract safety stack.

## Case 3: Strict Audit and Compliance Requirements
- Need traceability and immutable audit records.
- Security team requires redaction and retention policy.

Decide observability + logging + security utility stack.

## Case 4: Event-driven Order Pipeline
- Duplicate and delayed events observed.
- Need resilient processing and replay.

Decide messaging + resilience + dedup library stack.

## Case 5: Fast-moving Team, Regression Risk High
- Weekly releases, frequent schema changes.
- Production incidents from missing integration coverage.

Decide migration/testing/contract toolchain.
