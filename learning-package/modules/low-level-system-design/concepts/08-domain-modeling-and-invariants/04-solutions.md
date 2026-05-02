# Model Answers - domain modeling and invariants

## Purpose
Use this file to verify aggregate boundaries and invariant protection quality.

## Training Model Answers

### Level 1 Foundation
- Define aggregate roots and consistency boundaries clearly.
- List invariants as explicit statements.
- Allow state mutation only through root methods.

### Level 2 Extensibility
- Add features without bypassing aggregate protections.
- Keep policies external but enforce final checks in domain.
- Avoid exposing mutable internals.

### Level 3 Correctness
- Prevent invalid transitions through guard clauses.
- Design idempotent commands around domain identity.
- Handle concurrent updates with optimistic or pessimistic controls.

### Level 4 Quality
- Add invariant-focused tests (positive and violation cases).
- Audit events and logs at invariant-critical transitions.
- Refactor to remove duplicate invariant checks across layers.

### Level 5 Interview Simulation
- Explain aggregate sizing tradeoffs and consistency model.
- Defend invariants under failure and retry scenarios.
- Present extension strategy without invariant leaks.

## Production Model Answers

### Concept-Specific Expectations
- P1: close invariant bypass paths immediately.
- P2: centralize rule enforcement to one domain owner.
- P3: avoid duplicate actions through idempotent domain commands.
- P4: design compensation for partial consistency failures.
- P5: gate sensitive mutations with domain-level authorization checks.
- P6: evolve invariants with compatibility migration steps.
- P7: add invariant-breach telemetry and alerting.
- P8: run reconciliation and invariant audit reports post-fix.

## Self-Check Rubric (1 to 5)
- Invariant precision
- Boundary integrity
- Failure safety
- Evolution readiness
- Test depth
