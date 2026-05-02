# Production Issues - class collaboration and apis

## Issue P1 - Contract Ambiguity
Symptoms: callers interpret API outcomes differently.
Tasks: redesign result model and error taxonomy.

## Issue P2 - Collaboration Loop
Symptoms: cyclic service calls trigger latency and stack depth issues.
Tasks: break cycle and centralize orchestration.

## Issue P3 - Null Outcome Bug
Symptoms: null return triggers intermittent NPE in callers.
Tasks: use explicit result objects and contract tests.

## Issue P4 - API Chatter Latency
Symptoms: too many fine-grained calls in critical flow.
Tasks: redesign collaboration granularity.

## Issue P5 - Partial Success Hidden
Symptoms: one substep fails but API reports success.
Tasks: surface outcome states and compensations.

## Issue P6 - Breaking Change
Symptoms: old clients fail after new API shape.
Tasks: add compatibility endpoint/adapter and migration phases.

## Issue P7 - Unauthorized Collaboration Path
Symptoms: internal API allows privileged action without policy check.
Tasks: enforce authorization in use-case boundary.

## Issue P8 - Poor Diagnosis
Symptoms: hard to trace which collaboration step failed.
Tasks: add correlation IDs, structured logs, trace spans.

## Exit Criteria
- Stable API contracts
- Predictable outcomes
- Reduced call-chain complexity
- Diagnosable collaboration failures
