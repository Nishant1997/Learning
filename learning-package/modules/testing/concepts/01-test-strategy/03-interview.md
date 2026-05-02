# Test Strategy — Interview Questions

Questions are ordered by seniority. Expected answer depth increases at each level.

---

## Level 1: Junior (0–2 years)
*Tests: test type awareness, basic pyramid knowledge, tool familiarity.*

**Q1. What is the test pyramid?**
> The test pyramid is a model for distributing test types. The base (largest layer) is unit tests — many, fast, isolated. The middle is service/API tests — fewer, moderate speed. The top is E2E/integration tests — very few, slow, expensive. The shape exists because lower tests are cheaper to write and run. Inverting the pyramid (too many E2E) means slow CI, fragile suites, and poor debugging feedback.

**Q2. What is the difference between a unit test and an integration test?**
> A unit test exercises one class or small unit in isolation — all external dependencies are replaced with test doubles (mocks/stubs). An integration test uses real infrastructure (actual DB, actual Spring context, real broker) to verify that components work together.

**Q3. What tools do you use for testing in a Java/Spring project?**
> JUnit 5 as the test runner, AssertJ for assertions (fluent, readable), Mockito for mocking, and `@SpringBootTest` / `@WebMvcTest` / `@DataJpaTest` for Spring slices. Testcontainers for spinning up real Docker-based infrastructure. WireMock for simulating external HTTP APIs.

**Q4. What is Arrange-Act-Assert?**
> A structural pattern for tests: Arrange sets up inputs and collaborators; Act executes the single behavior under test; Assert verifies the outcome. The benefit is clarity — each test reads as a specification. A test with two Act steps typically signals it should be two separate tests.

---

## Level 2: Mid-Level (2–5 years)
*Tests: choosing test levels, test quality, coverage strategy.*

**Q1. When you write a new service class, how do you decide which tests to write and at which level?**
> Start with unit tests for business logic — any calculation, transformation, condition. Add slice tests (`@WebMvcTest`) for controller-level concerns: request mapping, validation errors, response shape. Add integration tests only for database queries or async messaging. If a test needs a Spring context but the class under test is pure logic, that's a smell — restructure.

**Q2. Why can high code coverage be misleading?**
> 100% line coverage only means every line executed once — it says nothing about branching behavior, negative paths, or error handling. A test that calls `process(validInput)` and never calls `process(null)` or `process(badInput)` can reach 100% line coverage. Branch coverage is better, but the real goal is covering every meaningful scenario, especially failure cases.

**Q3. What is a flaky test and what are the most common causes?**
> A flaky test passes and fails intermittently without code changes. Causes: (1) time dependency — using real `Instant.now()` which changes between runs; (2) shared mutable state — a static counter or cache that leaks between tests; (3) ordering dependency — one test assumes another ran first; (4) non-deterministic input — random values, unordered collections; (5) external service calls that can be slow or unavailable.

**Q4. How do you decide between `@SpringBootTest`, `@WebMvcTest`, and a plain unit test?**
> Plain unit test: for pure logic with no Spring involvement. `@WebMvcTest`: when you need the MVC stack (controller, filter, advice) but want to mock the service layer — fast compared to full context. `@SpringBootTest`: when you need the full context and/or real infrastructure. Start with the lightest test that can detect the bug; only escalate when lower-level tests cannot cover the behavior.

---

## Level 3: Senior (5–8 years)
*Tests: test strategy design, CI architecture, team testing culture.*

**Q1. Your team's CI pipeline takes 45 minutes. How do you approach diagnosing and reducing it?**
> First, measure by category: time each test class, identify which use full Spring context vs slices vs plain unit. Check for `@SpringBootTest` overuse in pure-logic tests. Split CI into two jobs: fast unit+slice tests on every commit; integration tests on merge. Use JUnit 5 `@Tag` to separate. Enable parallel test execution with Maven Surefire `forkCount`. Consider Testcontainers container reuse (`TESTCONTAINERS_REUSE_ENABLE=true`) to avoid cold-start overhead across integration tests.

**Q2. How do you introduce a testing culture in a team with no test discipline?**
> Start where value is highest and cost is lowest: add unit tests for classes that already get refactored or bugfixed often (they're the most unstable). Make the "path of least resistance" testable — constructor injection, small classes. Set a coverage floor gradually, not all at once. Show concrete examples: "We would have caught this in 30 seconds with this test." Don't enforce coverage as a metric — enforce it as a quality bar. Lead with paired test writing until habits form.

**Q3. What is the difference between fakes, stubs, and mocks?**
> A stub returns canned values — `when(repo.findById(1L)).thenReturn(Optional.of(order))`. A mock verifies interactions — `verify(emailService).send(...)`. A fake is a lightweight working implementation — an in-memory version of a repository or message bus. Prefer fakes for complex dependencies because they test behavior without fragile interaction verification. Use stubs to control input space. Use mocks only when the interaction itself is the behavior (e.g., verifying an audit event was published).

---

## Level 4: Staff / Principal (8+ years)
*Tests: testing architecture, cross-team strategy, tooling decisions.*

**Q1. How do you design a testing strategy for a platform with 20 microservices?**
> Service-level: each service owns its unit/slice/integration tests. Cross-service: contract tests (Pact) between consumers and providers replace brittle E2E tests. Shared: a regression suite against staging that runs on deploy. Define a "testing taxonomy" document that each team follows: what belongs at each level, which tools, which tagging conventions, and what CI triggers each tier. Shared Testcontainers base configurations avoid per-team reinvention.

**Q2. When would you recommend against using Mockito for a test?**
> When the mock setup is more complex than the behavior under test — that's a signal the design is wrong (too many dependencies, violation of single responsibility). When the thing being mocked is a value type or domain object — prefer instantiating real domain objects. When you need to verify a complex sequence of interactions — consider a fake or integration test instead; mock-heavy interaction tests break on harmless refactors. Rule: mock the boundary (external API, DB, queue), not the internals.
