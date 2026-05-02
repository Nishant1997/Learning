# Model Answers - concurrency and thread safety

## Purpose
Use this file to validate race prevention, lock design, and high-contention behavior.

## Training Model Answers

### Level 1 Foundation
- Identify all shared mutable states and ownership boundaries.
- Use consistent lock ordering to prevent deadlocks.
- Keep critical sections minimal and focused.

### Level 2 Extensibility
- Choose atomic structures for simple counters/flags.
- Use explicit locks for compound invariants.
- Bound thread pools and queues for controlled load.

### Level 3 Correctness
- Provide deterministic tests for race reproduction.
- Define retry with jitter and max-attempt policy.
- Ensure visibility with volatile/atomic or synchronization.

### Level 4 Quality
- Reduce contention with sharding/striped locks.
- Add metrics: lock wait time, queue depth, executor saturation.
- Make concurrency decisions explicit in design docs.

### Level 5 Interview Simulation
- Explain correctness proof sketch for critical operations.
- Compare pessimistic vs optimistic control under load.
- Include failure-mode and observability strategy.

## Production Model Answers

### Concept-Specific Expectations
- P1: enforce atomic reservation semantics.
- P2: apply lock ordering and timeout policy.
- P3: remove global lock bottlenecks.
- P4: fix stale-read bugs using proper visibility primitives.
- P5: contain executor exhaustion with bounded backpressure.
- P6: tune retry policy to avoid contention amplification.
- P7: add contention hotspots and blocked-thread diagnostics.
- P8: maintain concurrency regression suite and review checklist.

## Self-Check Rubric (1 to 5)
- Correctness under concurrency
- Contention control
- Failure handling
- Deterministic testing
- Runtime observability
