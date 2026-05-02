# Training Issues - domain modeling and invariants

## Purpose
Develop rigorous invariant-driven domain models that prevent invalid states.

## Level 1
### Issue 1.1 Invariant Catalog
List and formalize invariants for subscription billing domain.

### Issue 1.2 Aggregate Baseline
Design aggregate root methods that enforce state transitions.

## Level 2
### Issue 2.1 Value Object Rigor
Model Money, Address, and Period as immutable value objects.

### Issue 2.2 Rule Evolution
Add proration rule without invariant regressions.

## Level 3
### Issue 3.1 Cross-Aggregate Rule
Handle consistency rule spanning two aggregates.

### Issue 3.2 Event Modeling
Emit domain events while preserving aggregate boundaries.

## Level 4
### Issue 4.1 Illegal State Audit
Find all mutation paths that can bypass invariants and patch them.

### Issue 4.2 Domain Test Suite
Create invariant-focused tests with negative scenarios.

## Level 5
### Issue 5.1 Interview Scenario
Design invariant-safe model for booking + cancellation + refund flow.

## Output Required
- Invariant table
- Aggregate responsibilities
- Transition rules
- Error behavior
- Test plan
