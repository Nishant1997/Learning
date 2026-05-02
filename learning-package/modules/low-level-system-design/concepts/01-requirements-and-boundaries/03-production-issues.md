# Production Issues - requirements and boundaries

## Purpose
Practice production incidents caused by poor boundaries and missing invariant ownership.

## How To Use
1. Describe incident symptoms and impact.
2. Identify design root cause.
3. Propose immediate mitigation.
4. Propose long-term structural fix.

## Required Output Per Issue
- Impact and blast radius
- Root-cause model
- Short-term mitigation
- Long-term design changes
- Verification tests and metrics

## Issue P1 - Cross-Layer Leakage
Symptoms: controllers directly mutate persistence entities causing inconsistent state.
Tasks: restore domain boundary and guarded transitions.

## Issue P2 - Rule Duplication Drift
Symptoms: discount logic diverges between API and batch job.
Tasks: centralize policy ownership and add contract tests.

## Issue P3 - Retry Duplicate Orders
Symptoms: repeated client requests create duplicate orders.
Tasks: idempotency keys and duplicate-safe responses.

## Issue P4 - Partial Failure
Symptoms: inventory reserved but order not persisted.
Tasks: transaction boundary redesign and compensation flow.

## Issue P5 - Unauthorized Mutation
Symptoms: internal endpoint bypasses ownership checks.
Tasks: defense-in-depth authorization at use-case boundary.

## Issue P6 - Backward Compatibility Break
Symptoms: new request model breaks old clients.
Tasks: version-safe mapper and deprecation plan.

## Issue P7 - Operability Blind Spot
Symptoms: impossible to trace why invalid states appear.
Tasks: structured logs around state transitions.

## Issue P8 - Recovery Validation
Symptoms: fix deployed, but no proof that drift stopped.
Tasks: reconciliation query and health indicators.

## Severity Ladder
- Sev-1: corruption/security
- Sev-2: user-impacting flow break
- Sev-3: degraded behavior
- Sev-4: internal quality issue

## Exit Criteria
- Boundary ownership explicit
- Invariants enforced in model
- Retry-safe behavior verified
- Observability supports quick diagnosis
