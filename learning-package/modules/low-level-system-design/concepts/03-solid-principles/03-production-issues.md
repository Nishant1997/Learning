# Production Issues - solid principles

## Issue P1 - Inheritance Breakage
Symptoms: subclass violates base assumptions and causes runtime failures.
Tasks: redesign hierarchy and add contract tests.

## Issue P2 - Tight SDK Coupling
Symptoms: vendor SDK change breaks core domain.
Tasks: isolate with port-adapter boundary.

## Issue P3 - Fat Interface Instability
Symptoms: many classes break from one interface change.
Tasks: split interface by client needs.

## Issue P4 - Change Ripple
Symptoms: small policy change touches many modules.
Tasks: enforce SRP and policy encapsulation.

## Issue P5 - Over-Abstraction Cost
Symptoms: too many wrappers reduce readability and speed.
Tasks: remove unnecessary abstractions safely.

## Issue P6 - Feature Extension Delay
Symptoms: adding new behavior requires editing stable logic.
Tasks: introduce strategy/registry extension point.

## Issue P7 - Test Fragility
Symptoms: brittle tests due hidden dependencies.
Tasks: apply DIP and deterministic boundaries.

## Issue P8 - Postmortem Drill
Symptoms: recurring regressions despite patches.
Tasks: create SOLID-focused design review checklist.

## Exit Criteria
- Substitution safety proven
- Dependency boundaries stable
- Change impact reduced
- Tests less brittle
