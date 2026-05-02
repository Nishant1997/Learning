# Model Answers - SOLID principles

## Purpose
Use this guide to evaluate whether your design applies SOLID for maintainability and safe evolution.

## Training Model Answers

### Level 1 Foundation
- SRP: each class has one reason to change.
- OCP: new behavior is introduced through extension seams.
- LSP: subclasses preserve parent contracts.

### Level 2 Extensibility
- ISP: callers depend on minimal interfaces.
- DIP: high-level logic depends on abstractions, not concrete infrastructure.
- Replace condition-heavy flows with strategy/policy interfaces.

### Level 3 Correctness
- Contract tests verify LSP-compatible implementations.
- Error and retry handling are abstraction-driven and consistent.
- Idempotency is owned by use-case layer, not spread across adapters.

### Level 4 Quality
- Remove god classes by splitting orchestration and policies.
- Add seam-friendly constructors for testing.
- Track stability metrics: fan-in, fan-out, and churn on interfaces.

### Level 5 Interview Simulation
- Explain SOLID decisions tied to requirement changes.
- Show one anti-pattern and your refactor path.
- Communicate tradeoff between abstraction depth and complexity.

## Production Model Answers

### Concept-Specific Expectations
- P1: isolate responsibilities to stop cross-layer corruption.
- P2: centralize policy source to prevent drift.
- P3: make retry behavior consistent through a shared contract.
- P4: localize partial failure handling per responsibility boundary.
- P5: enforce authz in core abstraction, not only transport.
- P6: roll out new abstractions with backward compatibility adapters.
- P7: add observability at abstraction boundaries.
- P8: enforce SOLID review gates to prevent regression.

## Self-Check Rubric (1 to 5)
- Reason-to-change clarity
- Abstraction quality
- Substitutability safety
- Test seam quality
- Change isolation
