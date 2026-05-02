# Practice Problem Set: Data, Messaging, and Testing

## Problem 1: Migration Safety in Rolling Deploy

### Problem Statement
You need to add a new non-null column while using rolling deployments across multiple instances.

### Constraints
- Zero downtime
- Old and new app versions coexist during rollout
- Large table with 50M rows

### You Must Use
- Migration-first strategy
- Backward-compatible schema evolution

### Tasks
1. Design multi-step migration plan.
2. Avoid write failures during mixed-version period.
3. Define rollback plan.

### Expected Output
- Step-by-step migration sequence
- Risk register
- Validation checklist

---

## Problem 2: Duplicate Event Handling

### Problem Statement
Consumer processes duplicate events from broker and causes repeated side effects.

### Constraints
- At-least-once delivery
- High throughput events
- Exactly-once is too costly

### You Must Use
- Idempotent consumer pattern
- Dedup key storage strategy

### Tasks
1. Define idempotency key and retention policy.
2. Define handling for out-of-order events.
3. Define dead-letter and replay strategy.

### Expected Output
- Consumer algorithm
- Storage schema sketch
- Replay runbook

---

## Problem 3: Query Layer Choice (JPA vs jOOQ/QueryDSL/MyBatis)

### Problem Statement
Complex reporting query is slow and difficult to maintain in current repository code.

### Constraints
- Query has joins, aggregations, window logic
- Team skill variance
- Need maintainability + performance

### You Must Use
- Comparative decision framework

### Tasks
1. Choose one stack and justify with criteria.
2. Define migration approach from current implementation.
3. Define regression and performance test plan.

### Expected Output
- Decision matrix
- Migration milestones
- Performance acceptance criteria

---

## Problem 4: Integration Test Reliability

### Problem Statement
Unit tests pass but production fails due to DB and external API differences.

### Constraints
- CI budget limited
- Need confidence on critical paths
- Avoid flaky tests

### You Must Use
- Real dependency tests for critical path
- API stubbing for external dependencies

### Tasks
1. Decide what to run with real containers vs mocks/stubs.
2. Define test pyramid for backend service.
3. Define flaky test prevention strategy.

### Expected Output
- Test strategy by layer
- Critical path test list
- CI split (fast vs full)
