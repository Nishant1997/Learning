# Model Answers - design patterns structural

## Purpose
Use this answer key to validate composition patterns such as adapter, facade, decorator, and proxy.

## Training Model Answers

### Level 1 Foundation
- Choose adapter for interface mismatch, facade for complexity hiding.
- Decorators add behavior without mutating core class.
- Proxies control access, caching, or remote call boundaries.

### Level 2 Extensibility
- Add integration targets through adapters, not direct branching.
- Keep facade stable while internal collaborators evolve.
- Preserve single responsibility per structural component.

### Level 3 Correctness
- Ensure decorated behavior preserves base contract.
- Define failure and timeout behavior in proxies and facades.
- Keep adapters deterministic in mapping and error translation.

### Level 4 Quality
- Add contract tests for each adapter/decorator path.
- Benchmark overhead introduced by structural layers.
- Instrument integration boundaries for observability.

### Level 5 Interview Simulation
- Explain why structural pattern choice reduces coupling.
- Show migration strategy from legacy to new integration.
- Present maintainability vs complexity tradeoff.

## Production Model Answers

### Concept-Specific Expectations
- P1: stop structural leakage that exposes unstable internals.
- P2: consolidate adaptation logic to a single reusable path.
- P3: deduplicate repeated external calls through wrapper policy.
- P4: implement graceful degradation at facade boundary.
- P5: enforce security checks consistently through proxy layer.
- P6: keep old and new adapters active during transition.
- P7: add telemetry for adapter errors and facade fallback rates.
- P8: run structural regression tests for all decorated/proxied paths.

## Self-Check Rubric (1 to 5)
- Pattern fit
- Coupling reduction
- Contract preservation
- Operability
- Extensibility
