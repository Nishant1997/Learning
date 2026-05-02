# Training Issues - requirements and boundaries

## Purpose
Build strong requirement-to-object translation skills with explicit boundaries and invariants.

## How To Use
1. Read one issue and write assumptions first.
2. Design responsibilities before classes.
3. Draw one sequence flow for each issue.
4. Validate your output with the rubric.

## Required Output Per Issue
- Scope and assumptions
- Core entities/value objects
- Responsibilities per class
- Interface/API contracts
- Invariants and failure behavior
- Unit-test strategy

## Level 1 - Foundation
### Issue 1.1 Baseline Mapping
Design an order placement module from raw requirements.
Constraints: max 8 classes, at least 3 explicit invariants.

### Issue 1.2 Boundary Clarity
Split concerns into domain, orchestration, and infrastructure.
Constraints: domain must not depend on framework classes.

## Level 2 - Extensibility
### Issue 2.1 Add New Rule
Introduce partial order cancellation with minimal changes.
Expected focus: open-closed design and invariant protection.

### Issue 2.2 Multi-Channel Input
Support web and mobile request shapes without leaking DTOs into domain.

## Level 3 - Correctness
### Issue 3.1 Invariant Violation Hunt
Given a flawed model, identify where invariants can be bypassed and redesign.

### Issue 3.2 Retry-Safe Command
Make place-order idempotent under client retry.

## Level 4 - Quality
### Issue 4.1 Refactor God Service
Break a large OrderService into policy objects and use-case orchestrator.

### Issue 4.2 Testability Upgrade
Introduce deterministic dependencies (clock/id generator) and contract tests.

## Level 5 - Interview Simulation
### Issue 5.1 Timed Round
Solve a complete requirement-to-object design in 60 minutes and defend tradeoffs.

## Scoring Rubric (1-5)
- Requirement coverage
- Boundary clarity
- Invariant ownership
- Extensibility
- Testability
- Communication

## Common Mistakes
- Starting with patterns instead of requirements
- Mixing validation across layers inconsistently
- Allowing external code to mutate aggregate state
