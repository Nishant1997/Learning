# Level 4 — Staff: Test Architecture and Team Standards

## Focus

Design system-level test architecture. Establish and enforce team testing standards. Introduce contract testing across services. Optimize context caching. Write a performance regression gate.

---

## Problems

1. Audit a codebase that has 40 `@SpringBootTest` classes and 15 different context configurations. Produce a remediation plan: group tests into shared context base classes, move appropriate tests to `@WebMvcTest` slices, and estimate the CI time reduction. Write the proposed base class structure.

2. Write an ArchUnit rule that enforces: no `@SpringBootTest` test class contains more than 5 `@Test` methods (any more should be a `@WebMvcTest`). Wire the rule into a test that will fail if the constraint is violated.

3. Design a `platform-test-support` shared library (module structure and 3 key classes) for a team owning 8 microservices. Each class must solve a real pain point: shared container base, auth mock factory, standard error envelope matcher.

4. Write a JMH benchmark for a critical `OrderSearchEngine.search(query)` method and design a CI gate that fails the build if throughput drops more than 15% from a baseline stored in `src/test/resources/benchmarks/baseline.json`.

5. Write a provider-side Pact verification test (`@Provider`, `@PactBroker`, `@State`) for `OrderService`. Implement two `@State` methods: "order 123 exists in CONFIRMED state" and "no orders exist". Verify the contract downloaded from the Pact Broker.

---

## Completion Criteria

- Context consolidation plan shows concrete before/after context counts.
- ArchUnit rule is executable (not pseudocode) and fails on a synthetic violation.
- Shared library design names 3 classes with their responsibilities and key methods.
- JMH benchmark has correct warmup/measurement/fork settings; CI gate script computes percentage delta.
- Pact `@State` methods set up data via the real repository — not mocked.
