# Answer Key: 01 JSON and Response Contracts

## What a correct answer must contain

### Problem 1: Backward-compatible field addition
Required points:
1. Additive-only field changes.
2. Tolerant parsing for unknown fields.
3. Compatibility test matrix with old and new payloads.

High-quality additions:
- Explicit DTO annotations for alias or ignore-unknown behavior.
- Rollout phases and monitoring for parse failures.

### Problem 2: Money precision bug
Required points:
1. Use BigDecimal, not floating point.
2. Define scale and rounding policy.
3. Reject malformed numeric payloads with consistent error schema.

### Problem 3: Error envelope standardization
Required points:
1. Single error DTO shape across services.
2. Error code taxonomy (validation, business, system).
3. requestId or traceId included.

### Problem 4: Unknown enum handling
Required points:
1. Fallback strategy for unknown enum values.
2. Contract docs updated with compatibility note.
3. Test proving old client and new server can coexist.

## Scoring hints
- 5/5 library choice if answer names exact methods or annotations.
- 5/5 production readiness only if rollout and observability are included.
