# Production Issues - design patterns structural

## Issue P1 - Adapter Breakage
Symptoms: third-party SDK update breaks domain behavior.
Tasks: isolate mapping and add compatibility tests.

## Issue P2 - Decorator Order Bug
Symptoms: retry occurs before auth check leading to policy bypass.
Tasks: define decorator ordering contract.

## Issue P3 - Facade Bloat
Symptoms: facade owns too much business logic and becomes bottleneck.
Tasks: rebalance responsibilities.

## Issue P4 - Proxy Latency
Symptoms: access proxy adds major overhead on hot path.
Tasks: optimize or narrow proxy scope.

## Issue P5 - Composition Cycle
Symptoms: accidental recursive decorator/proxy composition.
Tasks: detect and prevent cyclic wiring.

## Issue P6 - Error Translation Loss
Symptoms: adapter swallows actionable error details.
Tasks: structured error mapping strategy.

## Issue P7 - Test Blind Spot
Symptoms: composition interactions untested in integration.
Tasks: add chain-level contract tests.

## Issue P8 - Incident Diagnosis Gap
Symptoms: cannot tell which wrapper failed.
Tasks: add wrapper-level logging/trace metadata.

## Exit Criteria
- Stable boundary adaptation
- Safe composition ordering
- Diagnosable wrapper failures
