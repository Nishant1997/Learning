# LLD Practice Interview Framework

Before timed practice, complete:
- training/01-training-roadmap.md
- production/01-production-readiness-checklist.md

## Timed Structure (45 to 60 min)

1. 5 min: Clarify requirements and constraints.
2. 10 min: Identify classes, value objects, and invariants.
3. 10 min: Define APIs and interaction sequence.
4. 10 min: Explain extensibility and pattern choices.
5. 10 min: Discuss edge cases, concurrency, testing, and tradeoffs.

## Candidate Checklist

- Are responsibilities cohesive?
- Are invariants explicitly enforced?
- Are dependencies inverted where needed?
- Is error handling explicit?
- Is design testable without heavy mocking?
- Is design production-safe under retries, concurrency, and failures?

## Interviewer Follow-ups

- Add a new payment method with minimal changes.
- Make the design thread-safe for concurrent updates.
- Support auditing and rollback for critical operations.
- Reduce latency without breaking maintainability.
