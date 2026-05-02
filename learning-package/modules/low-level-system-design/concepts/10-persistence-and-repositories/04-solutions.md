# Model Answers - persistence and repositories

## Purpose
Use this guide to validate repository contracts, transaction boundaries, and mapping integrity.

## Training Model Answers

### Level 1 Foundation
- Repositories expose domain-focused interfaces, not ORM details.
- Define transaction boundaries by use-case consistency needs.
- Keep mapping logic explicit and testable.

### Level 2 Extensibility
- Add new query paths through specifications/read models.
- Keep write model and read model concerns separated where useful.
- Introduce schema changes via migration-safe adapters.

### Level 3 Correctness
- Protect writes with unique constraints and idempotency keys.
- Handle optimistic locking or conflict detection deterministically.
- Ensure retries do not produce duplicate side effects.

### Level 4 Quality
- Add repository contract tests against realistic data states.
- Benchmark critical queries and watch N+1 patterns.
- Emit metrics for transaction retries and lock conflicts.

### Level 5 Interview Simulation
- Explain storage tradeoffs and consistency guarantees.
- Show rollback and compensation strategy.
- Defend index and schema evolution choices.

## Production Model Answers

### Concept-Specific Expectations
- P1: remove persistence entity mutation from upper layers.
- P2: centralize write-path rule enforcement.
- P3: prevent duplicate inserts on retries.
- P4: redesign transaction scope for partial failure tolerance.
- P5: enforce data-level authorization boundaries.
- P6: roll out schema and mapper updates safely.
- P7: add read/write latency and error observability.
- P8: run reconciliation jobs after incident fixes.

## Self-Check Rubric (1 to 5)
- Contract quality
- Consistency guarantees
- Retry safety
- Performance awareness
- Migration readiness
