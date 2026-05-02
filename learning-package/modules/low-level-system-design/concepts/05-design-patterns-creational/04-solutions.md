# Model Answers - design patterns creational

## Purpose
Use this file to self-check your object-creation choices and lifecycle safety.

## Training Model Answers

### Level 1 Foundation
- Prefer factories when creation logic branches by context.
- Use builders when object validity needs staged construction.
- Keep constructors simple and invariant-safe.

### Level 2 Extensibility
- Add new product variants by extending factory/policy, not caller branching.
- Keep creation dependencies injectable.
- Avoid hard-coded singletons unless lifecycle is truly global.

### Level 3 Correctness
- Enforce mandatory fields at creation time.
- Make creation commands idempotent where retries can happen.
- Validate ownership and permission before object creation.

### Level 4 Quality
- Test creation flows with contract and edge-case tests.
- Separate creation policy from orchestration path.
- Add metrics for invalid-create attempts and creation latency.

### Level 5 Interview Simulation
- Explain why factory/builder/prototype choices match constraints.
- Compare alternative creation designs and tradeoffs.
- Present risk controls for invalid state creation.

## Production Model Answers

### Concept-Specific Expectations
- P1: block invalid object creation and quarantine bad requests.
- P2: remove duplicated creation rules from multiple services.
- P3: support duplicate-safe creation via idempotency key.
- P4: rollback partial create flows and clean temporary resources.
- P5: enforce authz before any materialized object is committed.
- P6: preserve compatibility as constructor contracts evolve.
- P7: add diagnostics around factory decisions and failures.
- P8: maintain creation regression matrix across variants.

## Self-Check Rubric (1 to 5)
- Creation clarity
- Validity guarantees
- Extensibility
- Retry safety
- Testability
