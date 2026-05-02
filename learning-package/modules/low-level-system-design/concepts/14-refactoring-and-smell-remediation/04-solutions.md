# Model Answers - refactoring and smell remediation

## Purpose
Use this file to self-check safe refactoring and smell-remediation decisions.

## Training Model Answers

### Level 1 Foundation
- Identify high-impact smells first: god class, duplication, hidden coupling.
- Define behavior-preservation constraints before refactor.
- Create a small-step plan with checkpoints.

### Level 2 Extensibility
- Introduce interfaces and extraction seams incrementally.
- Move one responsibility at a time.
- Keep old behavior covered with characterization tests.

### Level 3 Correctness
- Validate equivalence before and after each step.
- Preserve idempotency and failure semantics during migration.
- Avoid broad rewrites without rollback paths.

### Level 4 Quality
- Measure improvement via complexity/churn/coupling reduction.
- Add review checklist for smell regression prevention.
- Document architecture decisions for future consistency.

### Level 5 Interview Simulation
- Explain prioritization and sequencing strategy.
- Defend incremental migration over big-bang rewrite.
- Present risks, guardrails, and rollback points.

## Production Model Answers

### Concept-Specific Expectations
- P1: contain risk by isolating unstable hotspots first.
- P2: remove duplicated logic with shared policy modules.
- P3: preserve retry-safe behavior while extracting code.
- P4: run canary and fallback for partial rollouts.
- P5: keep security checks intact during refactor.
- P6: maintain compatibility between old and new paths.
- P7: instrument before/after behavior for confidence.
- P8: enforce regression safety nets and postmortem actions.

## Self-Check Rubric (1 to 5)
- Refactor safety
- Smell prioritization
- Behavior preservation
- Risk control
- Measurable quality gains
