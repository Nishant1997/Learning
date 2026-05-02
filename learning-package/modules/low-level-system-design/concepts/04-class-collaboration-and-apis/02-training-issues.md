# Training Issues - class collaboration and apis

## Purpose
Strengthen collaboration design so classes communicate through stable contracts with minimal coupling.

## Level 1
### Issue 1.1 API Contract Baseline
Design API signatures for checkout workflow with explicit error outcomes.

### Issue 1.2 Tell-Do Principle
Refactor deep object navigation into direct service collaboration.

## Level 2
### Issue 2.1 Facade Design
Create a facade for multi-step flow while keeping domain logic in core classes.

### Issue 2.2 Result Type Modeling
Replace null/boolean outcomes with explicit result models.

## Level 3
### Issue 3.1 Chattiness Reduction
Reduce excessive cross-class call chains without creating god facade.

### Issue 3.2 Retry Contract
Define idempotent API behavior for retriable operations.

## Level 4
### Issue 4.1 Backward Compatible API Evolution
Add new field and behavior while preserving existing clients.

### Issue 4.2 Collaboration Test Suite
Create collaboration-level tests that verify contracts across classes.

## Level 5
### Issue 5.1 Interview Drill
Design and explain collaboration flow with failure modes in 15 minutes.

## Required Output
- API signatures
- Sequence diagram
- Error semantics
- Compatibility plan
- Test map
