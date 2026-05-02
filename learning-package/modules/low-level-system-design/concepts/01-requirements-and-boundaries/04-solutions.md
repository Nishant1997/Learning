# Model Answers - requirements and boundaries

## Purpose
Use this file to self-check your answers for training and production issues in this concept.

## How To Use
1. Attempt each issue before reading this file.
2. Compare your answer against the checkpoints.
3. Rewrite weak sections and re-score yourself.

## Training Model Answers

### Level 1 Foundation
- Start with assumptions, constraints, and non-goals.
- Separate domain, application, and infrastructure boundaries.
- Define at least 3 invariants and their owners.

### Level 2 Extensibility
- Add new rules through policy interfaces instead of branching in controllers.
- Keep DTO mapping outside domain objects.
- Show what changes and what does not change.

### Level 3 Correctness
- Make commands idempotent with request keys and dedup storage.
- Protect state transitions with guard methods on aggregate roots.
- Add tests for replay, timeout, and partial-failure paths.

### Level 4 Quality
- Refactor god services into use-case orchestrator + policy components.
- Inject clock and id generators for deterministic tests.
- Add structured logs around state transitions.

### Level 5 Interview Simulation
- Follow sequence: clarify -> model -> API -> failure modes -> tradeoffs.
- Present one rejected alternative and why.
- End with risks and next-step hardening plan.

## Production Model Answers

### P1 to P8 Expected Resolution Style
- Immediate mitigation to reduce blast radius.
- Root cause tied to boundary ownership.
- Structural fix with explicit contracts.
- Verification via tests, metrics, and reconciliation.

### Concept-Specific Expectations
- P1: re-establish domain boundary so controllers cannot mutate persistence entities.
- P2: centralize shared policy ownership and remove duplicated rules.
- P3: implement idempotency key and duplicate-safe response contract.
- P4: redesign transaction boundary and compensation for partial updates.
- P5: enforce authorization at use-case boundary, not only at endpoint layer.
- P6: introduce version-safe request mapping and deprecation rollout.
- P7: emit traceable transition logs with correlation IDs.
- P8: add reconciliation jobs and health indicators to prove drift stopped.

## Self-Check Rubric (1 to 5)
- Coverage of requirements and assumptions
- Boundary clarity and invariant ownership
- Retry and failure correctness
- Testability and observability
- Tradeoff communication
