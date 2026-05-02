# Model Answers - performance and memory

## Purpose
Use this file to validate latency optimization and memory-safe design decisions.

## Training Model Answers

### Level 1 Foundation
- Establish latency and memory baseline before optimization.
- Identify hot paths using profiling, not guesses.
- Track allocation-heavy operations and object lifetimes.

### Level 2 Extensibility
- Add caching where read patterns justify complexity.
- Keep cache invalidation ownership explicit.
- Design performance features behind configurable policies.

### Level 3 Correctness
- Preserve correctness under cache misses, stale data, and retries.
- Ensure throttling and backpressure prevent overload cascades.
- Validate memory visibility for runtime config toggles.

### Level 4 Quality
- Use benchmark tests for critical code paths.
- Add heap/GC telemetry and p95/p99 latency tracking.
- Optimize allocations and serialization overhead safely.

### Level 5 Interview Simulation
- Explain optimization priorities tied to SLOs.
- Show tradeoffs between memory, latency, and consistency.
- Present rollback plan for risky optimizations.

## Production Model Answers

### Concept-Specific Expectations
- P1: stop leak source and cap growth safely.
- P2: remove duplicated heavy computation paths.
- P3: contain retry storms causing latency spikes.
- P4: degrade gracefully under high load.
- P5: enforce secure throttling and quotas.
- P6: keep compatibility across cache/model changes.
- P7: add dashboards for latency, heap, and GC pauses.
- P8: validate fixes through controlled load and soak tests.

## Self-Check Rubric (1 to 5)
- Profiling discipline
- Optimization correctness
- Capacity awareness
- Memory hygiene
- Operational readiness
