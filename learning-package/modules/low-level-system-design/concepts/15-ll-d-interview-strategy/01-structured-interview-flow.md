# LLD Interview Strategy

## 1. What It Is and Why It Matters

LLD interviews evaluate your ability to shape maintainable object systems under constraints.
A repeatable structure improves clarity and confidence.

## 2. How It Works

Interview flow:
1. Clarify scope and assumptions.
2. Define entities, value objects, and invariants.
3. Sketch class diagram and key interfaces.
4. Walk through one core sequence.
5. Discuss extensibility, concurrency, and testing.

```text
Clarify -> Model -> APIs -> Sequence -> Tradeoffs -> Improvements
```

## 3. Common Approaches

- Start from one concrete use case.
- Prefer simple baseline design first, then evolve.
- Explicitly state tradeoffs and rejected alternatives.

## 4. Build From Scratch (Answer Template)

- Problem statement and boundaries.
- Core classes and responsibilities.
- Interaction flow for main operation.
- Extension points and pattern choice.
- Failure handling and tests.

## 5. Edge Cases and Failure Modes

- Jumping to patterns without requirements.
- Naming classes before defining responsibilities.
- Ignoring invariants and error behavior.

## 6. Interview Tradeoff Q and A

Q: What if you run out of time?
A: Lock a clean baseline design and discuss prioritized enhancements with explicit tradeoffs.

## 7. When Not To Use

- Avoid over-optimizing for interview theatrics over practical, executable design.
