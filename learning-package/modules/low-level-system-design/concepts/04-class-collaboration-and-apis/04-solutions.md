# Model Answers - class collaboration and APIs

## Purpose
Use this file to validate class interaction design and API contract quality.

## Training Model Answers

### Level 1 Foundation
- Sequence flows clearly show caller, orchestrator, domain, and gateway roles.
- APIs define required inputs, outputs, and failure responses.
- Collaboration keeps side effects explicit.

### Level 2 Extensibility
- New channels integrate through mappers and adapters, not core rewrites.
- API contracts remain stable while internals evolve.
- Avoid leaking persistence or transport types into domain.

### Level 3 Correctness
- Command paths are idempotent and conflict-aware.
- Error contracts classify retryable vs non-retryable failures.
- Timeout behavior and fallback policy are explicit.

### Level 4 Quality
- Orchestration logic is testable with mocked collaborators.
- Contract tests validate cross-component behavior.
- Logs include request ID and step-level outcome.

### Level 5 Interview Simulation
- Explain collaboration boundaries in one clean sequence.
- Defend API version strategy and compatibility decisions.
- Summarize operational risks and mitigations.

## Production Model Answers

### Concept-Specific Expectations
- P1: remove direct data-layer access from API handlers.
- P2: consolidate behavior into single collaboration path.
- P3: deduplicate retried requests using deterministic keys.
- P4: coordinate partial failure with compensation.
- P5: place authorization checks at API and use-case boundary.
- P6: use versioned contracts and compatibility adapters.
- P7: improve traceability across collaborating classes.
- P8: run replay and contract regression suites post-fix.

## Self-Check Rubric (1 to 5)
- Collaboration clarity
- API contract safety
- Failure handling
- Testability
- Operability
