# State, Tools, and Observability

## Design Pillars

1. State model: what the agent knows and when it updates.
2. Tool contracts: strict I/O schema and failure semantics.
3. Observability: traces, decisions, and action outcomes.

## Practical Checklist

1. Every tool call is logged with purpose and result.
2. Every state transition is attributable.
3. Every failure path has retry or escalation policy.

## Interview Checkpoints

1. Why is explicit state better than hidden prompt state?
2. How do you prevent unsafe tool actions?
3. Which telemetry helps debug agent failures fastest?
