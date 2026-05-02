# Production Issues - performance and memory

## Issue P1 - p99 Regression
Symptoms: latency spike after feature flag enabled.
Tasks: isolate design bottleneck and rollback-safe fix.

## Issue P2 - Memory Leak Pattern
Symptoms: heap grows continuously over time.
Tasks: identify retention source and redesign lifecycle.

## Issue P3 - Cache Stampede
Symptoms: synchronized cache expiry overloads backend.
Tasks: jittered TTL and request coalescing.

## Issue P4 - Serialization Overhead
Symptoms: large object graphs repeatedly serialized.
Tasks: slim DTO/read model strategy.

## Issue P5 - Excessive Allocation
Symptoms: GC pauses increase under load.
Tasks: reduce transient allocations on hot path.

## Issue P6 - Throughput Cliff
Symptoms: queue growth and timeout cascade.
Tasks: backpressure and bounded work queues.

## Issue P7 - Performance Fix Regression
Symptoms: optimization breaks invariant checks.
Tasks: restore correctness-first guardrails.

## Issue P8 - Verification Gap
Symptoms: no reliable metrics to prove improvement.
Tasks: add RED metrics and load-test thresholds.

## Exit Criteria
- Stable p95/p99
- Bounded memory behavior
- Measured improvements with no correctness regression
