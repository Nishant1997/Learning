# Production Issues - design patterns behavioral

## Issue P1 - Strategy Misconfiguration
Symptoms: wrong algorithm selected for premium users.
Tasks: harden strategy routing and guardrails.

## Issue P2 - Invalid State Transition
Symptoms: order jumps from CREATED to DELIVERED.
Tasks: enforce transition guards in state object.

## Issue P3 - Command Duplication
Symptoms: retried commands execute twice.
Tasks: command idempotency and dedupe store.

## Issue P4 - Observer Cascade Failure
Symptoms: one listener failure blocks others.
Tasks: isolate listeners and define retry/dead-letter behavior.

## Issue P5 - Chain Inconsistency
Symptoms: validator order differs by environment.
Tasks: deterministic chain assembly.

## Issue P6 - Template Hook Abuse
Symptoms: subclass hook breaks base invariants.
Tasks: constrain extension points.

## Issue P7 - Event Storm
Symptoms: high event volume overloads downstream handlers.
Tasks: backpressure and filtering strategy.

## Issue P8 - Debug Blind Spot
Symptoms: cannot trace behavior path taken.
Tasks: behavior-step observability markers.

## Exit Criteria
- Correct behavior routing
- Guarded transitions
- Safe async behavior under failure
