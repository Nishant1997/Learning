# Production Issues - ll d interview strategy

## Issue P1 - Interview-Only Design
Symptoms: design looks clean but fails real operational constraints.
Tasks: add production checklist pass.

## Issue P2 - Missing Failure Paths
Symptoms: happy path works, incident handling absent.
Tasks: integrate retry/timeout/fallback model.

## Issue P3 - Ambiguous API Contracts
Symptoms: implementation divergence after handoff.
Tasks: define explicit success/error contracts.

## Issue P4 - No Migration Plan
Symptoms: design assumes greenfield deployment only.
Tasks: add compatibility and rollout phases.

## Issue P5 - Security Blind Spot
Symptoms: auth and policy checks omitted from core flow.
Tasks: embed defense-in-depth in design narrative.

## Issue P6 - Poor Explainability
Symptoms: stakeholders cannot understand why choices were made.
Tasks: concise decision log and tradeoff matrix.

## Issue P7 - Incomplete Validation
Symptoms: no tests tied to design assumptions.
Tasks: map assumptions to verification plan.

## Issue P8 - Review Loop Failure
Symptoms: same design mistakes across mocks.
Tasks: post-round rubric and targeted drills.

## Exit Criteria
- Interview-ready and production-aware reasoning
- Explicit assumptions and verification paths
