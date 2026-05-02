# Test Strategy, Pyramid, and Tooling — Training

## What Is This

A test strategy defines which test types to write, in what proportion, and with which tools.
Without an explicit strategy teams default to too many slow integration tests and too few fast unit tests — CI feedback becomes slow and unreliable.

The classic test pyramid:
- **Base (many, fast):** unit tests — SUT in isolation, dependencies replaced with doubles.
- **Middle (fewer, moderate):** service/API tests — public HTTP boundary with mocked infrastructure.
- **Top (few, slow):** integration/E2E — real infrastructure, full flows.

---

## Test Pyramid vs Other Models

| Model | Base | Middle | Top |
|---|---|---|---|
| Classic Pyramid | Unit tests (most) | Service/API | E2E (few) |
| Trophy (Kent C. Dodds) | Static analysis | Unit | Integration (most) |
| Honeycomb (Spotify) | Unit | Integration (most) | E2E (fewest) |

**Rule for Java backends:** start with the pyramid. Most business logic is best tested at the unit level; integration tests verify real DB/queue wiring; a handful of smoke tests verify critical flows after deployment.

---

## Java Testing Toolchain

| Concern | Tool | Notes |
|---|---|---|
| Test runner | **JUnit 5** | Standard; Jupiter API; extensions via `@ExtendWith` |
| Assertion library | **AssertJ** | Fluent; descriptive failure messages; preferred over `Assertions.*` |
| Mocking / stubbing | **Mockito 5** | Industry standard; strict stubs mode by default |
| Spring slice tests | **Spring Boot Test** | `@WebMvcTest`, `@DataJpaTest`, `@SpringBootTest` |
| HTTP black-box tests | **REST Assured** | Fluent DSL against a running server |
| Fake HTTP server | **WireMock** | Simulate third-party HTTP APIs |
| Real DB/broker in tests | **Testcontainers** | Docker containers per test suite |
| Consumer contracts | **Pact** | Consumer-driven contract testing |
| Performance micro-bench | **JMH** | Java Microbenchmark Harness |

---

## Test Type Decision Matrix

| Scenario | Best test type | Tool(s) |
|---|---|---|
| Single class, pure logic, no I/O | Unit test | JUnit 5 + AssertJ |
| Service behavior with external dependencies | Unit test with mocks | JUnit 5 + Mockito |
| Controller request/response shape | Slice test | `@WebMvcTest` + MockMvc |
| Full API endpoint with DB | Spring integration test | `@SpringBootTest` + Testcontainers |
| Repository query correctness | Slice test | `@DataJpaTest` + H2 or Testcontainers |
| Third-party API behaviour | HTTP stub + unit | WireMock + Mockito |
| Service A calls Service B correctly | Contract test | Pact |
| Deploy safety check | Smoke test | REST Assured against staging |

---

## Code: Choosing the Right Level

```java
// BAD — testing an OrderService via full Spring context for pure arithmetic
@SpringBootTest
class OrderServiceTest {
    @Autowired OrderService orderService;
    @Test void total_includes_tax() { /* starts container, loads DB, etc. */ }
}

// GOOD — pure unit test for pure logic
class OrderPricingTest {
    @Test
    void total_includes_ten_percent_tax() {
        OrderPricing pricing = new OrderPricing(TaxRate.of(0.10));
        Money total = pricing.calculate(Money.of(100));
        assertThat(total).isEqualTo(Money.of(110));
    }
}

// GOOD — slice test when controller mapping matters
@WebMvcTest(OrderController.class)
class OrderControllerTest {
    @Autowired MockMvc mvc;
    @MockBean OrderService orderService;

    @Test
    void post_order_returns_201_with_location() throws Exception {
        given(orderService.create(any())).willReturn(UUID.randomUUID());
        mvc.perform(post("/orders").contentType(APPLICATION_JSON).content("{...}"))
           .andExpect(status().isCreated())
           .andExpect(header().exists("Location"));
    }
}
```

---

## Test Naming Conventions

```java
// Pattern 1: methodName_scenario_expectedBehavior
@Test void calculate_withNullInput_throwsIllegalArgument() {}

// Pattern 2: BDD-style (given/when/then or should_...)
@Test void should_apply_discount_when_order_exceeds_threshold() {}

// Pattern 3: Plain English (most readable in reports)
@Test void total_price_includes_tax() {}
```

---

## Test Quality Checklist

- Each test asserts exactly one behavior.
- Test name describes what and when (scenario), not just the method name.
- No shared mutable state between tests (`@BeforeEach` resets state).
- No hardcoded dates, random values, or network calls in unit tests.
- Arrange-Act-Assert sections are distinct (blank line separates them).
- Test failure message is self-describing without reading the code.

---

## Interview Checkpoints

1. What is the test pyramid and why does the shape matter?
2. When does it make sense to write more integration tests than unit tests?
3. What is the main problem with a strategy that relies heavily on E2E tests?
