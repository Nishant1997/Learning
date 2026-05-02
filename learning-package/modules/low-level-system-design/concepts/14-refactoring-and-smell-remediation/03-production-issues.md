# Production Issues - refactoring and smell remediation

## Issue P1 - Big-Bang Refactor Failure
Symptoms: massive refactor introduces multiple regressions.
Tasks: break into incremental safe slices.

## Issue P2 - Hidden Behavior Change
Symptoms: refactor alters edge-case semantics.
Tasks: characterization tests + contract checks.

## Issue P3 - Cyclic Dependency Outage
Symptoms: startup/runtime failures from circular wiring.
Tasks: decouple via boundary interfaces.

## Issue P4 - Legacy Risk Hotspot
Symptoms: one module blocks all feature delivery.
Tasks: isolate and strangle high-risk code paths.

## Issue P5 - Refactor Performance Regression
Symptoms: cleaner code but latency worsens.
Tasks: profile and optimize critical path.

## Issue P6 - Migration Partial Rollout Bug
Symptoms: mixed old/new paths conflict.
Tasks: compatibility adapters and feature flag choreography.

## Issue P7 - Team Inconsistency
Symptoms: divergent refactor styles create new smells.
Tasks: shared rubric and code review standards.

## Issue P8 - Repeat Smell Accumulation
Symptoms: same smells return after each sprint.
Tasks: preventive design checklist in PR process.

## Exit Criteria
- Behavior preserved
- Risks controlled
- Refactor outcomes measurable
