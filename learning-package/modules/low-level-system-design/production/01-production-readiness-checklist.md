# Production Readiness Checklist

Use this before shipping any major object-model change.

## Correctness and Invariants
- Invariants enforced inside aggregate/state transition methods.
- Illegal states are unrepresentable where possible.
- Business errors are explicit and mapped to stable API contracts.

## Concurrency and Data Integrity
- Shared mutable state audited for race conditions.
- Locking/CAS strategy documented for critical paths.
- Transaction boundaries explicit and minimal.

## Performance and Capacity
- Hot paths identified with target latency budgets.
- Time complexity and allocation profile reviewed.
- Caching policy includes invalidation and TTL strategy.

## Failure and Recovery
- External dependency failures modeled (retry, timeout, fallback).
- Idempotency for retriable operations.
- Graceful degradation behavior documented.

## Security and Privacy
- Authorization checks at boundary and use-case layer.
- Sensitive fields excluded from logs and traces.
- Input validation and defensive defaults in place.

## Test and Observability
- Unit tests for policy and invariant logic.
- Integration tests for persistence/adapters.
- Key metrics and structured logs defined for critical workflows.
