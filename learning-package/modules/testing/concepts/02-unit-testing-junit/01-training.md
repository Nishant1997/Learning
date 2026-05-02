# Unit Testing with JUnit 5 — Training

## What Is This

JUnit 5 (the Jupiter API) is the standard test runner for Java. A unit test verifies the behavior of one class or small unit in complete isolation — all external dependencies are replaced by test doubles. The result is tests that are fast (milliseconds), deterministic, and easy to diagnose.

---

## Where and Why to Use

| Situation | Use a unit test |
|---|---|
| Business logic: calculations, transformations, state transitions | Yes |
| Domain model invariants and error conditions | Yes |
| Utility classes, validators, parsers | Yes |
| Controller request mapping and response shaping | No — use `@WebMvcTest` |
| Database queries | No — use `@DataJpaTest` |
| Full service flow touching real infra | No — use integration test |

---

## JUnit 5 API at a Glance

| Annotation / Class | Purpose |
|---|---|
| `@Test` | Marks a method as a test case |
| `@BeforeEach` | Runs before each test method (setup) |
| `@AfterEach` | Runs after each test method (teardown) |
| `@BeforeAll` | Runs once before all tests (static) |
| `@AfterAll` | Runs once after all tests (static) |
| `@DisplayName("...")` | Human-readable test name in reports |
| `@Nested` | Groups related tests into inner classes |
| `@ParameterizedTest` | Runs one test with multiple argument sets |
| `@ValueSource` | Simple single-value parameter source |
| `@MethodSource` | Stream of complex argument objects |
| `@CsvSource` | Inline CSV argument pairs |
| `@EnumSource` | All or selected enum values |
| `@RepeatedTest(n)` | Run the same test n times |
| `@Tag("unit")` | Categorize for CI filtering |
| `@Disabled("reason")` | Skip a test with explanation |
| `@TempDir` | Injects a temporary directory path |
| `assertThrows(E, () -> ...)` | Assert an exception is thrown |
| `assertAll(...)` | Assert multiple conditions in one test |
| `assumeTrue(...)` | Skip test if assumption fails |

---

## AssertJ Assertions

AssertJ is preferred over JUnit's built-in assertions for its readable failure messages.

```java
// Basic assertions
assertThat(actual).isEqualTo(expected);
assertThat(actual).isNotNull();
assertThat(actual).isInstanceOf(OrderConfirmation.class);

// String assertions
assertThat(message).contains("orderId").startsWith("Order");

// Collection assertions
assertThat(items).hasSize(3).containsExactly(item1, item2, item3);
assertThat(errors).containsKey("email").doesNotContainKey("phone");

// Numeric assertions
assertThat(price).isGreaterThan(BigDecimal.ZERO).isLessThanOrEqualTo(maxPrice);

// Exception assertions
assertThatThrownBy(() -> pricing.calculate(null))
    .isInstanceOf(IllegalArgumentException.class)
    .hasMessageContaining("amount must not be null");

// Soft assertions — reports all failures, not just first
assertSoftly(softly -> {
    softly.assertThat(order.status()).isEqualTo(CONFIRMED);
    softly.assertThat(order.total()).isEqualTo(Money.of(99.99));
    softly.assertThat(order.items()).hasSize(2);
});
```

---

## Code Examples

### A. Basic unit test with Arrange-Act-Assert

```java
class OrderDiscountTest {

    private final OrderDiscountService service = new OrderDiscountService();

    @Test
    @DisplayName("Orders over $100 receive a 10% loyalty discount")
    void orders_over_threshold_receive_loyalty_discount() {
        // Arrange
        Order order = Order.builder()
            .subtotal(Money.of(150))
            .customer(Customer.loyaltyMember())
            .build();

        // Act
        Money discountedPrice = service.apply(order);

        // Assert
        assertThat(discountedPrice).isEqualTo(Money.of(135)); // 150 - 10%
    }

    @Test
    void orders_below_threshold_receive_no_discount() {
        Order order = Order.builder()
            .subtotal(Money.of(50))
            .customer(Customer.loyaltyMember())
            .build();

        assertThat(service.apply(order)).isEqualTo(Money.of(50));
    }
}
```

### B. Testing exception behavior

```java
@Test
void negative_amount_throws_IllegalArgumentException() {
    assertThatThrownBy(() -> Money.of(-1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("amount must be positive");
}

@Test
void null_input_throws_NullPointerException() {
    OrderPricing pricing = new OrderPricing();
    assertThatNullPointerException()
        .isThrownBy(() -> pricing.calculate(null));
}
```

### C. Parameterized tests

```java
@ParameterizedTest(name = "tax rate {0} on {1} = {2}")
@MethodSource("taxScenarios")
void tax_applied_correctly(double rate, double subtotal, double expected) {
    Money result = new TaxCalculator(rate).apply(Money.of(subtotal));
    assertThat(result).isEqualTo(Money.of(expected));
}

static Stream<Arguments> taxScenarios() {
    return Stream.of(
        Arguments.of(0.10, 100.0, 110.0),
        Arguments.of(0.20, 50.0,  60.0),
        Arguments.of(0.00, 75.0,  75.0)
    );
}

// Simpler: @CsvSource for straightforward cases
@ParameterizedTest
@CsvSource({
    "BRONZE, 100, 100",
    "SILVER, 100, 95",
    "GOLD,   100, 90"
})
void tier_discount_applied_correctly(String tier, int price, int expectedPrice) {
    Money result = loyaltyService.apply(Tier.valueOf(tier), Money.of(price));
    assertThat(result).isEqualTo(Money.of(expectedPrice));
}
```

### D. Lifecycle and shared setup

```java
class PaymentServiceTest {

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        // Reset fresh for every test — no shared mutable state
        paymentService = new PaymentService(new FakePaymentGateway());
    }

    @Test
    void successful_charge_returns_confirmation() { ... }

    @Test
    void declined_card_returns_failure_result() { ... }
}
```

### E. Nested tests for grouped scenarios

```java
@DisplayName("WorkflowValidator")
class WorkflowValidatorTest {

    private WorkflowValidator validator = new WorkflowValidator();

    @Nested
    @DisplayName("when input is valid")
    class WhenValid {
        @Test void should_return_empty_errors() { ... }
        @Test void should_return_true_for_isValid() { ... }
    }

    @Nested
    @DisplayName("when required field is missing")
    class WhenMissingField {
        @Test void should_report_exactly_one_error() { ... }
        @Test void error_message_contains_field_name() { ... }
    }
}
```

---

## Test Quality Rules

1. **One behavior per test.** If a test has two `//Act` sections, it should be two tests.
2. **Name the scenario.** `@DisplayName("order total includes tax when customer is in UK")` beats `testCalculate()`.
3. **No logic in tests.** No `if`, `for`, or `while` in test code — they hide bugs in test setup.
4. **Deterministic inputs.** No `new Date()`, `UUID.randomUUID()`, or random ports without injection.
5. **Assert on outcomes, not implementation.** Don't assert that a private method was called; assert on the returned value or state change.

---

## Interview Checkpoints

1. Why should a test have exactly one Act step?
2. When would you use `@ParameterizedTest` instead of multiple individual tests?
3. Why is `assertSoftly` useful and when would you prefer it over individual assertions?
