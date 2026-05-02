# Model Answers - validation and error modeling

## Purpose
Use this file to self-check validation layering and error contract design.

## Training Model Answers

### Level 1 Foundation
- Split validation by layer: transport, business, and persistence constraints.
- Define clear error categories with machine-readable codes.
- Keep user-facing and internal diagnostics separate.

### Level 2 Extensibility
- Add rules through validator composition, not duplicated condition blocks.
- Keep domain validation independent of framework annotations.
- Maintain backward-compatible error envelopes.

### Level 3 Correctness
- Classify retryable, non-retryable, and conflict errors.
- Ensure idempotent behavior on retried failed commands.
- Prevent partial side effects before validation pass.

### Level 4 Quality
- Add contract tests for error schema.
- Add negative-path tests for malformed and malicious inputs.
- Instrument validation failure metrics by rule category.

### Level 5 Interview Simulation
- Explain why each validation belongs to its layer.
- Show error taxonomy and client handling expectations.
- Defend tradeoffs between strictness and usability.

## Production Model Answers

### Concept-Specific Expectations
- P1: enforce one authoritative validation path.
- P2: eliminate duplicated rule sets across entry points.
- P3: protect retries with deterministic conflict/error semantics.
- P4: guarantee safe rollback for partial execution failures.
- P5: avoid security information leakage in error responses.
- P6: keep old clients working with stable error contracts.
- P7: expose error rates and categories with alert thresholds.
- P8: verify reduced recurrence through failure-pattern analysis.

## Self-Check Rubric (1 to 5)
- Validation separation
- Error clarity
- Failure safety
- Compatibility
- Observability
