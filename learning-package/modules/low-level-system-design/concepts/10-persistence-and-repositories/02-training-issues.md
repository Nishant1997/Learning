# Training Issues - persistence and repositories

## Purpose
Build clean persistence boundaries that protect domain logic and enable evolvability.

## Level 1
### Issue 1.1 Repository Interface Baseline
Define repository contracts for aggregate root operations.

### Issue 1.2 Mapping Boundary
Design mapping from persistence model to domain model safely.

## Level 2
### Issue 2.1 Transaction Scope
Set transaction boundaries for multi-step use-case.

### Issue 2.2 Read vs Write Model
Separate read optimization from invariant-enforced writes.

## Level 3
### Issue 3.1 Concurrency Control
Choose optimistic vs pessimistic strategy for conflicting updates.

### Issue 3.2 Outbox Pattern
Design reliable event publishing after persistence changes.

## Level 4
### Issue 4.1 ORM Leakage Refactor
Remove persistence annotations and lazy-loading assumptions from domain.

### Issue 4.2 Migration Safe Design
Plan schema evolution without breaking repository contracts.

## Level 5
### Issue 5.1 Interview Drill
Design persistence strategy for booking + cancellation + refund.

## Output Required
- Repository APIs
- Transaction map
- Consistency strategy
- Failure handling
- Test strategy
