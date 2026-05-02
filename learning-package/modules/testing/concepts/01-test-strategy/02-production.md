# Test Strategy — Production Issues

---

## Issue Type 1: Slow CI Pipeline Due to Over-Integration-Testing

**Symptoms:** CI takes 20-40+ minutes. Engineers stop running tests locally. Feedback loops break down. PRs queue up. Flaky test retries add more time.

**How to Identify:**
- Run `mvn test -Dtest.verbose=true` and time by test class.
- Check how many tests use `@SpringBootTest` vs plain unit tests.
- Measure: `find src/test -name '*Test.java' | xargs grep -l "@SpringBootTest" | wc -l` vs total test count.

**Root Cause:**
Too many tests use the full Spring context when they only need to test pure logic. A Spring context boot adds 3-10 seconds per unique config. If every test class boots Spring, overall suite time multiplies.

**Fix:**
```java
// Before: Spring context started for a pure utility
@SpringBootTest
class OrderTotalCalculatorTest {
    @Autowired OrderTotalCalculator calc;
    @Test void test() { ... }
}

// After: plain instantiation
class OrderTotalCalculatorTest {
    private final OrderTotalCalculator calc = new OrderTotalCalculator(TaxRate.UK);
    @Test void test() { ... }
}
```

Categorize tests explicitly using JUnit 5 tags and split CI jobs:
```java
@Tag("unit")      // Fast, no Spring context
@Tag("slice")     // Spring slice context
@Tag("integration") // Testcontainers / full Spring
```
```xml
<!-- pom.xml: separate Surefire for unit vs integration -->
<plugin>
  <artifactId>maven-surefire-plugin</artifactId>
  <configuration>
    <groups>unit,slice</groups>      <!-- on every commit -->
  </configuration>
</plugin>
<plugin>
  <artifactId>maven-failsafe-plugin</artifactId>
  <configuration>
    <groups>integration</groups>     <!-- on merge to main only -->
  </configuration>
</plugin>
```

---

## Issue Type 2: Flaky Tests Causing Random Build Failures

**Symptoms:** A test passes locally but fails in CI. It fails intermittently in CI but passes on retry. Tests that depend on execution order fail when run in isolation.

**How to Identify:**
- Re-run the failing test 10 times with `mvn test -Dtest=FlakyTest -Dsurefire.rerunFailingTestsCount=5`.
- Enable `@TestMethodOrder(MethodOrderer.Random.class)` to detect order dependency.
- Check if the test uses real time (`new Date()`, `Instant.now()`).
- Check for static state or shared mutable fields.

**Common Root Causes and Fixes:**

```java
// CAUSE 1: Time dependency — fails near midnight or on different timezones
// Fix: inject a Clock
public class TokenValidator {
    private final Clock clock; // inject in constructor
    public boolean isValid(String token) {
        return token.expiry().isAfter(clock.instant());
    }
}
@Test void expired_token_is_rejected() {
    Clock fixed = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), UTC);
    TokenValidator v = new TokenValidator(fixed);
    assertThat(v.isValid(expiredToken)).isFalse();
}

// CAUSE 2: DB state leaks between tests
// Fix: @Transactional on test OR use @Sql to reset fixtures
@Transactional  // rolls back after each test
@DataJpaTest
class OrderRepositoryTest { ... }

// CAUSE 3: Shared static counter or singleton
// Fix: reset in @BeforeEach
@BeforeEach void setUp() {
    IdGenerator.reset(); // explicit reset
}
```

---

## Issue Type 3: Low Coverage on Critical Paths Despite High Percentage

**Symptoms:** 80% code coverage but bugs in payment, auth, or data validation paths. Coverage number creates false confidence.

**How to Identify:**
- Use JaCoCo branch coverage, not just line coverage: `mvn jacoco:report`.
- Look at uncovered branches in `target/site/jacoco/index.html`.
- Check: are the uncovered lines in error handling, null paths, and boundary conditions?

**Fix — Target coverage where risk is highest:**
```java
// Every payment path covered
@ParameterizedTest
@MethodSource("paymentScenarios")
void chargeCard_coversAllOutcomes(ChargeScenario scenario) {
    given(gateway.charge(any())).willReturn(scenario.gatewayResponse());
    PaymentResult result = paymentService.charge(scenario.request());
    assertThat(result.status()).isEqualTo(scenario.expectedStatus());
}

static Stream<ChargeScenario> paymentScenarios() {
    return Stream.of(
        success(),
        cardDeclined(),
        networkTimeout(),
        insufficientFunds()
    );
}
```

**Coverage configuration — enforce minimums selectively:**
```xml
<execution>
  <id>check</id>
  <goals><goal>check</goal></goals>
  <configuration>
    <rules>
      <rule>
        <element>CLASS</element>
        <includes>
          <include>com.example.payment.*</include>  <!-- strict on payments -->
        </includes>
        <limits>
          <limit>
            <counter>BRANCH</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.90</minimum>
          </limit>
        </limits>
      </rule>
    </rules>
  </configuration>
</execution>
```

---

## Issue Type 4: Tests Pass in Isolation, Fail in Full Suite

**Symptoms:** Running one test class passes. Running the full suite fails on that class. Often order-dependent.

**How to Identify:**
- Run `mvn test -Dsurefire.failIfNoSpecifiedTests=false -Dtest=FailingTest` — passes.
- Run full suite — fails. Confirms state leak.
- Use `@TestMethodOrder(MethodOrderer.Random.class)` to surface order sensitivity.

**Fix:**
```java
// Clean static state before each test
@BeforeEach void reset() {
    AuditEventStore.clear(); // always reset shared static
}

// For Spring context: use @DirtiesContext if a test mutates context state
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
```

---

## Interview Checkpoints

1. What would you investigate first if CI test suite time doubled over 6 months?
2. How do you find and fix a flaky test caused by time dependency?
3. Why is line coverage a misleading success metric?
