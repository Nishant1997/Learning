# Production Issues - domain modeling and invariants

## Issue P1 - Invariant Bypass
Symptoms: direct repository writes produce invalid state.
Tasks: enforce writes through aggregate methods only.

## Issue P2 - Multi-Step Drift
Symptoms: partial updates break consistency across workflow steps.
Tasks: redesign transactional boundaries and compensations.

## Issue P3 - Mutable Value Object Bug
Symptoms: shared mutable values alter historical records.
Tasks: immutability and copy-on-write policy.

## Issue P4 - Rule Duplication Conflict
Symptoms: rule differs between service and aggregate.
Tasks: single source of domain rule truth.

## Issue P5 - Event Ordering Gap
Symptoms: out-of-order domain events break read model.
Tasks: ordering guarantees and idempotent projection updates.

## Issue P6 - Performance vs Invariant Tradeoff
Symptoms: optimization bypasses checks.
Tasks: preserve invariant path while optimizing read/write split.

## Issue P7 - Migration Risk
Symptoms: schema change threatens invariant semantics.
Tasks: migration validation gates and rollback checkpoints.

## Issue P8 - Recovery Validation
Symptoms: fix deployed, but no confidence in invariant health.
Tasks: invariant health metrics and periodic audits.

## Exit Criteria
- Invariant ownership clear
- Illegal states blocked
- Recovery and observability defined
