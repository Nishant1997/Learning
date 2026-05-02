# Production Issues - testability and design quality

## Issue P1 - Flaky Test Gate
Symptoms: CI intermittently fails on timing-dependent tests.
Tasks: deterministic clock/random boundaries.

## Issue P2 - Regression Escapes
Symptoms: repeated defects in same logic area.
Tasks: add focused characterization and contract tests.

## Issue P3 - Integration-only Coverage
Symptoms: slow brittle suite with poor root-cause signal.
Tasks: rebalance test layers.

## Issue P4 - Hidden Dependency Failure
Symptoms: tests pass locally but fail in staging due implicit env dependency.
Tasks: explicit dependency configuration.

## Issue P5 - Mock Overfitting
Symptoms: tests tightly coupled to internal calls.
Tasks: behavior-focused tests and interface contracts.

## Issue P6 - Risky Refactor Freeze
Symptoms: team avoids refactor due low confidence.
Tasks: characterization tests and stepwise refactor plan.

## Issue P7 - Quality Drift
Symptoms: style and boundary quality degrade release to release.
Tasks: enforce design review rubric.

## Issue P8 - Operational Defect Repeats
Symptoms: same class of bug reappears after hotfix.
Tasks: convert incident into permanent quality tests.

## Exit Criteria
- Deterministic tests
- Clear layer-wise test coverage
- Faster defect localization
