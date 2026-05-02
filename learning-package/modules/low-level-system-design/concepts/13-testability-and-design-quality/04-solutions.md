# Model Answers - testability and design quality

## Purpose
Use this guide to evaluate design-for-testability decisions and quality controls.

## Training Model Answers

### Level 1 Foundation
- Introduce seams for time, IDs, external clients, and randomness.
- Keep units deterministic with clear input/output boundaries.
- Separate orchestration logic from side-effecting adapters.

### Level 2 Extensibility
- Add behavior via interfaces without rewriting existing tests.
- Use contract tests for shared abstractions.
- Keep fixtures minimal and intention-revealing.

### Level 3 Correctness
- Cover edge cases with property and scenario tests.
- Ensure retries and failures are reproducible in tests.
- Remove hidden dependencies that cause flaky behavior.

### Level 4 Quality
- Add mutation or change-impact checks on critical logic.
- Enforce quality gates in CI for reliability-sensitive modules.
- Track flaky test trends and failure clustering.

### Level 5 Interview Simulation
- Explain test pyramid tradeoffs for the design.
- Show how design choices improve velocity and confidence.
- Present a practical regression strategy.

## Production Model Answers

### Concept-Specific Expectations
- P1: eliminate untestable static/global hidden dependencies.
- P2: unify assertion logic to prevent test drift.
- P3: make retry behavior deterministic in tests and code.
- P4: inject failures to validate compensation paths.
- P5: add authorization and abuse-case test matrix.
- P6: keep contract tests for backward compatibility.
- P7: expose quality signals and flaky-test diagnostics.
- P8: harden CI gates and review checklist post-incident.

## Self-Check Rubric (1 to 5)
- Seam quality
- Determinism
- Coverage depth
- Regression protection
- Maintainability
