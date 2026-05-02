# Training Issues - testability and design quality

## Purpose
Build designs that are easy to verify, refactor, and maintain over time.

## Level 1
### Issue 1.1 Dependency Clarity
Refactor service to constructor-injected dependencies only.

### Issue 1.2 Deterministic Time
Introduce clock abstraction for time-sensitive logic.

## Level 2
### Issue 2.1 Test Pyramid Fit
Separate unit, integration, and contract tests for one workflow.

### Issue 2.2 Mock Minimization
Refactor to reduce brittle deep mocks.

## Level 3
### Issue 3.1 Contract Test Suite
Create shared contract tests for multiple implementations.

### Issue 3.2 Side-Effect Isolation
Move I/O to boundaries and keep domain logic pure.

## Level 4
### Issue 4.1 Legacy Hard-to-Test Module
Improve testability in incremental steps without behavior changes.

### Issue 4.2 Quality Gate
Define design-quality checklist for pull requests.

## Level 5
### Issue 5.1 Interview Drill
Explain how your design choices improve confidence under change.

## Output Required
- Before/after testability map
- Test strategy by layer
- Determinism safeguards
- Maintenance tradeoff notes
