# Model Answers - security and defensive design

## Purpose
Use this answer key to validate threat-aware LLD and defense-in-depth controls.

## Training Model Answers

### Level 1 Foundation
- Start with assets, actors, trust boundaries, and threats.
- Enforce least privilege and deny-by-default access.
- Validate and sanitize all external inputs.

### Level 2 Extensibility
- Add features through policy-driven authorization layers.
- Keep security checks centralized and reusable.
- Separate authn, authz, and auditing responsibilities.

### Level 3 Correctness
- Make sensitive commands idempotent and replay-resistant.
- Protect state-changing APIs against CSRF/replay and tampering.
- Ensure secrets are never logged and are rotated safely.

### Level 4 Quality
- Add abuse-case tests and negative security tests.
- Instrument auth failures, anomaly rates, and policy denials.
- Include secure defaults and safe fallback behavior.

### Level 5 Interview Simulation
- Explain threat model and control mapping quickly.
- Defend security tradeoffs with usability and performance impact.
- End with incident response and hardening backlog.

## Production Model Answers

### Concept-Specific Expectations
- P1: immediately block unauthorized mutations and quarantine impact.
- P2: remove scattered policy checks and enforce one trusted path.
- P3: prevent replay/duplicate attack effects via nonce or idempotency key.
- P4: guarantee audit trails and compensation in partial failures.
- P5: implement layered authorization at endpoint and domain boundaries.
- P6: roll out security changes with compatibility and migration guardrails.
- P7: add security telemetry, alerting, and forensic context.
- P8: execute post-incident hardening with verification gates.

## Self-Check Rubric (1 to 5)
- Threat coverage
- Control correctness
- Abuse resistance
- Incident readiness
- Auditability
