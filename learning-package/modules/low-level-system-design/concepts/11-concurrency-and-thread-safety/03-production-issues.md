# Production Issues - concurrency and thread safety

## Issue P1 - Double Reservation
Symptoms: same seat/inventory reserved by two requests.
Tasks: atomic reservation redesign.

## Issue P2 - Deadlock Incident
Symptoms: threads blocked with circular lock waiting.
Tasks: lock ordering policy and timeout strategy.

## Issue P3 - Throughput Collapse
Symptoms: global lock serializes all operations.
Tasks: finer-grained locking or lock-free redesign.

## Issue P4 - Visibility Bug
Symptoms: worker threads ignore updated config flag.
Tasks: proper volatile/atomic synchronization.

## Issue P5 - Executor Exhaustion
Symptoms: unbounded queue causes memory pressure.
Tasks: bounded queues and backpressure policy.

## Issue P6 - Retriable Race
Symptoms: retries amplify contention and failures.
Tasks: retry jitter and conflict-aware retry rules.

## Issue P7 - Debug Blind Spot
Symptoms: no data to analyze lock contention hotspots.
Tasks: add contention metrics and thread diagnostics.

## Issue P8 - Postmortem Hardening
Symptoms: race recurs after patch.
Tasks: concurrency regression suite and code review gate.

## Exit Criteria
- Deterministic correctness under load
- Controlled contention
- Observability for thread behavior
