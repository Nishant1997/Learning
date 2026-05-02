# Training Roadmap

## Phase 1: Foundations (Week 1)

Goal: translate requirements to cohesive classes.

Tasks:
- Solve one small domain daily (wallet, cart, booking).
- Explicitly list invariants before writing classes.
- Produce one class diagram and one sequence flow each day.

Exit criteria:
- No god class.
- Clear entity vs value object distinction.
- API methods with explicit success/failure behavior.

## Phase 2: Pattern Application (Week 2)

Goal: apply patterns by problem fit, not by memorization.

Tasks:
- Implement one Strategy, one State, one Adapter, one Decorator exercise.
- Refactor one if-else heavy flow into polymorphism.
- Compare two alternative designs and document tradeoffs.

Exit criteria:
- Pattern choice justified by change scenario.
- Extension requires minimal edits to stable classes.

## Phase 3: Runtime Correctness (Week 3)

Goal: design for concurrency, validation, and persistence boundaries.

Tasks:
- Make one module thread-safe and prove behavior with tests.
- Add validation at boundary and invariant layer.
- Introduce repository interfaces and transaction boundaries.

Exit criteria:
- No shared mutable state without protection.
- Business errors modeled explicitly.
- Infra concerns isolated from domain core.

## Phase 4: Interview Simulation (Week 4)

Goal: solve LLD problems within 45-60 minutes.

Tasks:
- 3 timed case studies.
- 1 design review after each attempt.
- 1 refactor pass based on feedback.

Exit criteria:
- Consistent problem-solving structure.
- Clear communication of tradeoffs.
- Strong defense of design decisions.
