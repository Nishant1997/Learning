# Contract, Performance, and Advanced Test Types — Production Issues

## Issue Type 1: Contract Drift — Provider Changes Break Consumers Silently

**Symptoms**
- Consumer service starts throwing 422 / 500 errors in staging.
- Provider team renamed a JSON field without notifying consumers.
- Consumer and provider tests pass individually; the failure appears only in a deployed environment.

**How to Identify**
- Check if there is a Pact Broker or any contract artifact shared between the two services.
- Look at the provider's git history: field rename, `@JsonProperty` change, or serialization configuration change.
- Run a manual compatibility check: deserialize the previous saved API response against the current provider's response.

**Root Cause**
No consumer-driven contract exists. The teams rely on documentation and communication — both of which lag behind code changes.

**Fix**

```java
// Consumer: write a Pact test that generates a contract file
// This test lives in the consumer's repository
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "order-service")
class OrderClientContractTest {

    @Pact(consumer = "checkout-service")
    RequestResponsePact getOrder(PactDslWithProvider builder) {
        return builder
            .given("order ABC exists")
            .uponReceiving("GET order by id")
                .path("/orders/ABC").method("GET")
            .willRespondWith()
                .status(200)
                .body(newJsonBody(b -> {
                    b.stringType("id");
                    b.stringMatcher("status", "CONFIRMED|PENDING");
                    b.numberType("total");
                }).build())
            .toPact();
    }
    // ... test method executes OrderClient against mock server
}

// Provider: run pact verification test on every CI build
// If the provider renames "total" to "amount", this test FAILS before deployment
@Provider("order-service")
@PactBroker
class OrderServiceContractVerificationTest {
    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verify(PactVerificationContext ctx) { ctx.verifyInteraction(); }
}
```

Pipeline rule: deployment of provider is blocked if any consumer pact verification fails.

---

## Issue Type 2: High Line Coverage but Tests Don't Catch Real Bugs

**Symptoms**
- Code coverage reports 85%+ line coverage.
- A critical boundary condition bug (`< vs <=`) ships to production.
- Tests were written after the fact to cover branches, not to verify behavior.

**How to Identify**
- Run Pitest: `mvn test-compile org.pitest:pitest-maven:mutationCoverage`
- Check mutation score. If < 60%, your tests have assertions but no behavioral sensitivity.
- Look for tests that `assertThat(result).isNotNull()` — they cover code but assert nothing meaningful.

**Root Cause**
Coverage measures which lines ran, not whether the tests would fail if the logic changed. Tests that execute all branches but only assert `result != null` do not kill mutants.

**Fix**

```java
// BAD: high coverage, zero mutation kills
@Test
void discount_applied() {
    Money result = pricer.apply(Money.of(100), GOLD_CUSTOMER);
    assertThat(result).isNotNull();   // ← never fails regardless of bug
}

// GOOD: specific behavioral assertion — changing the discount % kills this mutant
@Test
void gold_customer_gets_20_percent_discount() {
    Money result = pricer.apply(Money.of(100), GOLD_CUSTOMER);
    assertThat(result).isEqualByComparingTo(Money.of(80));
}

// ALSO: test boundary values that mutants probe
@ParameterizedTest
@CsvSource({"99.99,0.00", "100.00,20.00", "100.01,20.00"})
void discount_boundary_at_100(double input, double expectedDiscount) {
    Money discount = pricer.calculateDiscount(Money.of(input), GOLD_CUSTOMER);
    assertThat(discount).isEqualByComparingTo(Money.of(expectedDiscount));
}
```

Add Pitest to CI with `<mutationThreshold>75</mutationThreshold>` — builds fail if mutation score drops below the threshold.

---

## Issue Type 3: JMH Benchmark Results Are Inconsistent and Misleading

**Symptoms**
- Benchmarks show wildly different results on repeated runs (5× variance).
- A "fast" benchmark run inside a unit test reveals the new code is 10× faster — but it's not.
- Performance regression is declared fixed based on a System.currentTimeMillis delta.

**How to Identify**
- Look for timing code in unit tests: `long start = System.nanoTime()`.
- Benchmark runs in the same JVM as other tests (no `@Fork`).
- Warmup iterations are absent or < 3.

**Root Cause**
Java JIT compilation profile is different across runs. Without warmup, you time the interpreted/un-optimized code. Without forking, other tests or JVM initialization warm the JIT in unexpected ways.

**Fix**

```java
// BAD: timing in a unit test — completely unreliable
@Test
void pricing_is_fast() {
    long start = System.nanoTime();
    for (int i = 0; i < 10_000; i++) engine.calculate(request);
    long ms = (System.nanoTime() - start) / 1_000_000;
    assertThat(ms).isLessThan(500);  // meaningless — JIT state varies
}

// GOOD: proper JMH benchmark with warmup and forked JVM
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)      // 5 × 1s warmup — JIT stabilizes
@Measurement(iterations = 10, time = 1)
@Fork(1)                                // separate JVM — clean slate
@State(Scope.Thread)
public class PricingEngineBenchmark {
    private PricingEngine engine;
    private PriceRequest request;

    @Setup public void setup() { engine = new PricingEngine(); request = buildRequest(); }

    @Benchmark
    public Money calculate() {
        return engine.calculate(request);  // result consumed by JMH — no dead-code elimination
    }
}
```

Run benchmarks in a dedicated CI job on a consistent machine (no autoscaling), record results to a time-series store, and alert on regressions > 20%.

---

## Issue Type 4: E2E tests Are Flaky and Block CI

**Symptoms**
- E2E tests fail 1 in 5 runs for timing/network reasons.
- Teams start ignoring E2E failures ("it's probably a flake").
- Merging feature branches requires 2–3 CI retries.

**How to Identify**
- Check test history for E2E test names that appear in failure reports > 20% of the time.
- Look for `Thread.sleep(...)` in E2E setup code.
- Check if tests wait for UI elements with hard-coded delays rather than explicit waits.

**Root Cause**
E2E tests depend on timing (page load time, network latency, startup time) rather than explicit state signals. "Wait 3 seconds for DB to initialize" is inherently fragile.

**Fix**

```java
// BAD: fixed sleep
Thread.sleep(3000);  // assumes DB is ready in 3 seconds

// GOOD: poll with a condition + timeout
await()
    .atMost(Duration.ofSeconds(10))
    .pollInterval(Duration.ofMillis(200))
    .until(() -> orderRepository.count() == 1);  // condition-based, not time-based

// Also: reduce E2E test count — each test must cover a full user journey
// Target: ≤ 5 E2E tests per service; edge cases belong in unit/API tests
```

Stabilize by:
1. Using Awaitility for condition-based waits.
2. Pre-seeding test data via API calls rather than UI interactions.
3. Isolating each E2E test with its own database state (Testcontainers or scoped schema).

---

## Issue Type 5: Smoke Test Points to Wrong Environment

**Symptoms**
- Smoke test passes in CI but the production endpoint is broken.
- Smoke test is run against a `localhost` URL hardcoded in the test.
- Smoke test never actually validates the deployed artifact.

**How to Identify**
- Check the base URL used by the smoke test — is it `localhost` or a configurable property?
- Verify the smoke test is triggered AFTER deployment, not during build.
- Check if smoke test is in the same Maven module as unit tests (runs during build, not post-deploy).

**Root Cause**
Smoke tests are part of the unit test phase and use an embedded server, so they validate the build artifact but not the deployed instance.

**Fix**

```yaml
# CI pipeline: smoke tests run as a post-deployment step, not during build
stages:
  - build             # mvn verify (unit + api + integration tests)
  - deploy            # deploy to staging
  - smoke             # run smoke tests against staging base URL

# Smoke test configuration
smoke_test:
  script:
    - mvn test -pl smoke-tests -DSMOKE_BASE_URL=https://staging.example.com
```

```java
// Smoke test reads base URL from environment
@SpringBootTest(webEnvironment = NONE)  // no embedded server
class SmokeTest {
    @Value("${SMOKE_BASE_URL:http://localhost:8080}")
    String baseUrl;

    @Test
    void health_endpoint_returns_up() {
        RestTemplate rt = new RestTemplate();
        ResponseEntity<String> resp = rt.getForEntity(baseUrl + "/actuator/health", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(OK);
    }
}
```

---

## Interview Checkpoints

1. A provider changes a JSON field name. How does Pact catch this before deployment?
2. Your code has 90% coverage but 30% mutation score. What does this tell you?
3. What is the correct way to run a performance benchmark in Java?
