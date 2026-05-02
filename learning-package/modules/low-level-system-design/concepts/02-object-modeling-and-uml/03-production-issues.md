# Production Issues - object modeling and uml

## Purpose
Train on incidents caused by weak object models and mismatched runtime behavior.

## Issue P1 - Anemic Model Drift
Symptoms: business rules scattered in services and controllers.
Tasks: move invariants into aggregate methods.

## Issue P2 - Value Object Mutability Bug
Symptoms: shared address object mutated unexpectedly across orders.
Tasks: enforce immutability and copy semantics.

## Issue P3 - Mapping Explosion
Symptoms: API DTO and entity mappings diverge after schema changes.
Tasks: define anti-corruption mapping boundary.

## Issue P4 - Aggregate Boundary Violation
Symptoms: direct repository updates bypass aggregate checks.
Tasks: enforce write access through aggregate root only.

## Issue P5 - Sequence Mismatch
Symptoms: actual call order differs from intended design, causing stale reads.
Tasks: align orchestration sequence and transactional scope.

## Issue P6 - High Latency from Graph Loading
Symptoms: over-eager object graph hydration impacts p99.
Tasks: redesign query/read model separation.

## Issue P7 - Compatibility Break
Symptoms: downstream expects old model semantics.
Tasks: introduce translation adapter and migration plan.

## Issue P8 - Recovery Review
Symptoms: fixes shipped but model still unclear to new team members.
Tasks: produce living class/sequence docs and review checklist.

## Output Required
- Root cause
- Redesign
- Migration plan
- Tests
- Observability updates
