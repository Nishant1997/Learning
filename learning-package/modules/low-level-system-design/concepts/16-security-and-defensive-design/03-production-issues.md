# Production Issues - security and defensive design

## Issue P1 - IDOR/BOLA Leak
Symptoms: user accesses another user's resource by ID.
Tasks: enforce ownership checks at use-case boundary.

## Issue P2 - Fail-Open Authorization
Symptoms: policy service timeout defaults to allow.
Tasks: redesign to fail closed.

## Issue P3 - Sensitive Log Exposure
Symptoms: tokens/PII appear in logs.
Tasks: redaction and safe logging policy.

## Issue P4 - Replay Abuse
Symptoms: tokenized operation replayed successfully.
Tasks: one-time token semantics and idempotency controls.

## Issue P5 - Injection Surface
Symptoms: unvalidated payload reaches internal parser.
Tasks: strict schema validation and sanitization.

## Issue P6 - Secret Handling Risk
Symptoms: credentials loaded from static config files.
Tasks: move to secret manager and rotation policy.

## Issue P7 - Privilege Drift
Symptoms: role changes not enforced consistently.
Tasks: centralized policy evaluation and cache invalidation.

## Issue P8 - Incident Recovery
Symptoms: breach fixed but hardening incomplete.
Tasks: containment checklist, regression tests, audit hooks.

## Exit Criteria
- Defense-in-depth authorization
- Sensitive data protection
- Replay/injection resistance
- Security observability and auditability
