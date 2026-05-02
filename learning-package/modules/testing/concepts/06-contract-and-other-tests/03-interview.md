# Contract, Performance, and Advanced Test Types — Interview Questions

## L1 — Fundamentals (Junior)

**Q1. What is contract testing and why is it different from integration testing?**

Integration testing verifies that two services work together in a shared environment. Contract testing defines and enforces the expected API shape as a standalone artifact (a "pact" or contract file) that each service tests against independently. With integration testing, a breaking change is discovered when services are deployed together. With contract testing, the provider's build fails when it breaks a consumer's expectation — before either service is deployed.

---

**Q2. What is mutation testing and what problem does it solve?**

Mutation testing automatically introduces small code changes (mutants) — like changing `>` to `>=`, removing a `return` statement, or negating a condition — and then runs the test suite. If a mutant is not caught by any test, it "survives." The mutation score (percentage of mutants killed) indicates how effective the tests are at detecting real bugs. The problem it solves: high line coverage can coexist with weak tests that execute code but don't assert the right values.

---

**Q3. What is a smoke test and when is it run?**

A smoke test is a minimal check that a deployed service is alive and connected. It verifies basic health: the `/actuator/health` endpoint returns 200, the database connection is active, and critical endpoints respond. It is run AFTER deployment to staging or production, not during the build phase. It is a sanity check, not a functional verification — all edge cases are tested earlier in the pipeline.

---

**Q4. What is the E2E test pyramid rule about quantity?**

The pyramid rule: E2E tests should be few (typically 2–5 per service that represents distinct user journeys). E2E tests are slow (10–60 seconds each), brittle (environment and network dependent), and expensive to maintain. Each E2E test should cover a complete critical user journey end-to-end. Edge cases, error paths, and field-level validation belong in unit or API tests — not E2E tests.

---

**Q5. What is JMH and why should you use it instead of `System.nanoTime()` in a loop?**

JMH (Java Microbenchmark Harness) is a framework designed specifically for Java performance measurement. It handles: JIT warmup (running code many times before measuring so the JIT can reach steady state), dead-code elimination prevention (consuming benchmark results), JVM fork isolation (running in a fresh JVM to avoid pollution from other code), and statistical reporting across multiple iterations. A manual `System.nanoTime()` loop misses all of these — the JIT may optimize away the code being measured, or measure before the JIT has compiled the hot path.

---

## L2 — Intermediate

**Q6. What is the Pact consumer-driven contract flow from test to deployment gate?**

1. Consumer team writes a Pact test in their repository. Running it generates a pact JSON file.
2. The pact file is published to a Pact Broker (central artifact store).
3. On every provider CI build, the provider runs a verification test that downloads the pact from the Broker and verifies each interaction against the real application.
4. If verification fails (field renamed, status code changed), the provider build fails.
5. Deployment gate: the CI pipeline uses `can-i-deploy` (Pact CLI) to check if consumer and provider are mutually compatible before allowing either to deploy to production.

---

**Q7. How do you write a Pact consumer test that is not too strict?**

Use matchers instead of exact values:
```java
newJsonBody(body -> {
    body.stringType("id");                          // any non-null string
    body.stringMatcher("status", "CONFIRMED|PENDING|CANCELLED");  // must match pattern
    body.numberType("total");                       // any number
    body.array("items", arr -> arr
        .object(item -> item.stringType("sku").integerType("qty")));
})
```
`stringType` means "must be a string, value doesn't matter." This avoids coupling the contract to specific test data values that will change. The contract specifies shape and type, not data.

---

**Q8. What is a Pitest "surviving mutant" and what action should you take?**

A surviving mutant is a code change (e.g., `>=` changed to `>`) that none of your tests detected. The mutated code ran, returned a different result, and no test assertion caught it. The action you take: add a test that specifically exercises the boundary where the mutant lives. For `>=` vs `>`, add a parameterized test that passes exactly `x = threshold` and asserts the correct behavior at that boundary.

---

**Q9. How do you write a benchmark to measure the performance of a JSON serialization step?**

```java
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5)
@Measurement(iterations = 10)
@Fork(1)
@State(Scope.Thread)
public class SerializationBenchmark {

    private ObjectMapper mapper;
    private OrderDto dto;

    @Setup
    public void init() throws Exception {
        mapper = new ObjectMapper().findAndRegisterModules();
        dto = new OrderDto(UUID.randomUUID(), "CONFIRMED", BigDecimal.valueOf(99.99));
    }

    @Benchmark
    public String serializeOrder() throws Exception {
        return mapper.writeValueAsString(dto);  // JMH consumes the return value
    }
}
```

`Throughput` mode measures operations/second. Never benchmark inside a `@Test` method in JUnit — the JVM lifecycle is wrong.

---

## L3 — Senior

**Q10. A provider team wants to add a new required field to a response. How do they do this safely with Pact?**

1. The field must first be added as **optional** in the provider's response — the new field is present but consumers do not yet rely on it.
2. The provider publishes a pact verification with the new field present. Existing consumer pacts pass because they don't require the new field (Pact consumer matchers are additive — extra fields are fine).
3. Consumer teams update their Pact consumer tests to assert the new required field.
4. Once all consumers have updated their pacts and published them, the field is guaranteed to be relied upon.
5. Only now can the provider make the field truly required in validation.

This is the Expand-Contract pattern applied to contracts.

---

**Q11. You run Pitest and find a mutation score of 45% with 80% line coverage. What is your diagnosis and plan?**

**Diagnosis:** Tests have high execution coverage (80% of lines run) but low behavioral sensitivity (only 45% of mutations caught). The likely causes are: tests that assert `isNotNull()` instead of specific values, tests that execute code paths but miss boundary conditions, and tests written purely to raise coverage numbers rather than to verify behavior.

**Plan:**
1. Run the Pitest report: identify the top surviving mutant categories (arithmetic operator mutations, conditional boundary mutations, return value mutations).
2. For each surviving mutant, add a test that specifically threatens it — boundary values, exact expected results.
3. Review existing tests: replace every `isNotNull()` / `isTrue()` assertion with a specific behavioral assertion.
4. Set `<mutationThreshold>65</mutationThreshold>` in pom.xml; raise it by 5% per sprint until reaching 80%.

---

**Q12. How do you decide what level of the test pyramid a new test scenario belongs at?**

Ask three questions:
1. **Where is the logic?** If it's pure domain logic with no I/O, it belongs in a unit test.
2. **Does it require real infrastructure?** If the behavior requires a real database query, Kafka message, or HTTP call, it belongs in an integration test.
3. **Is it about the HTTP contract (status, headers, error shape)?** It belongs in an API slice test.
4. **Does it represent a full user journey that no lower test can cover?** Consider E2E — but this should be rare (< 5 scenarios per service).

The fallback rule: push the test as far DOWN the pyramid as possible. If a behavior can be verified in a unit test, it should not be in an integration test.

---

## L4 — Staff / Lead

**Q13. How would you introduce contract testing into a platform with 15 services that currently have no contracts?**

Do not attempt to retroactively write pact tests for all existing interactions at once — this is too expensive. Instead:

1. **New services first**: mandate Pact for any new service (provider and consumer). This builds native adoption in greenfield work.
2. **Target high-risk integrations**: identify which existing service pairs have the most production incidents related to API drift. Start there — these have the highest ROI.
3. **Provider-initiated verification**: for existing services, write provider verification tests that check currently deployed consumer behavior (record and replay). This creates a safety net without requiring consumer teams to change first.
4. **Pact Broker as the gate**: once 2–3 critical integrations are covered, introduce `can-i-deploy` as a deployment gate in the CI pipeline for those services.
5. **Expand quarterly**: add 2–3 service integrations per quarter. Track percentage of inter-service calls covered by contracts as a platform maturity metric.

---

**Q14. A critical algorithm runs 5× slower after a refactoring. How do you build a performance regression gate into your CI pipeline?**

1. Write a JMH benchmark that measures the algorithm under a representative input set.
2. Store the baseline throughput metric in a versioned artifact (JSON file in `src/test/resources/benchmarks/baseline.json`).
3. In CI, run the benchmark and compare current throughput to baseline.
4. Fail the build if throughput drops more than 15% (`(current - baseline) / baseline < -0.15`).
5. Run benchmarks on a consistent machine (dedicated CI node with pinned instance type — never serverless or autoscaled), to prevent false positives from infrastructure variation.
6. Update the baseline intentionally after validated refactorings with a signed approval commit.

```groovy
// Example Jenkinsfile gate
stage('Performance Gate') {
    sh 'java -jar target/benchmarks.jar -rf json -rff result.json'
    sh 'python3 ci/check_perf_regression.py result.json baseline.json 0.15'
}
```
