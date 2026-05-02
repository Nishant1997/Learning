# Level 3 — Senior (5-8 years)

Focus: multi-concept design, production hardening, and incident diagnosis.

## Problems

1. Implement v1 and v2 API versions for a breaking field rename with migration window.
2. Design one transactional workflow across order + inventory + payment with rollback semantics.
3. Implement row-level authorization using custom `PermissionEvaluator`.
4. Apply timeout + circuit breaker + fallback to 3 dependencies with different SLAs.
5. Build incident triage workflow: latency alert -> trace -> dependency -> mitigation.

## Completion Criteria

- Versioning strategy documented with sunset plan.
- Transaction boundaries explicit and tested for rollback.
- Fallback activation has metrics + alerts.
- One runbook exists for top latency incident pattern.
