# Design Review Rubric

Score each design from 1 to 5 across these dimensions:

1. Requirement coverage
- Are all primary use cases represented?
- Are assumptions explicit?

2. Object boundaries
- Are responsibilities cohesive?
- Any god objects or anemic domain model issues?

3. Correctness
- Are invariants enforced where state changes happen?
- Is failure behavior explicit and predictable?

4. Extensibility
- Can new behavior be added with minimal edits?
- Are extension points intentional and clear?

5. Runtime concerns
- Thread safety and transaction boundaries addressed?
- Hot path complexity and memory implications considered?

6. Testability
- Can business logic be unit tested without heavy infra mocking?
- Are dependencies explicit and injectable?

7. Communication quality
- Is the design easy to explain under interview constraints?
- Are tradeoffs and alternatives articulated?
