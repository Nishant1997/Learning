# Unit Testing with JUnit 5 — Production Issues

---

## Issue Type 1: Brittle Tests That Break on Every Refactor

**Symptoms:** Renaming a private method or moving a field causes 10+ tests to fail, even though external behavior hasn't changed. Test suite becomes a refactoring tax instead of a safety net.

**How to Identify:**
- Count test failures per non-behavior PR: if >5 tests break on a rename, tests are testing implementation.
- Look for assertions on field values, call counts of internal methods, or specific log messages.
- Look for tests that construct a class then call private methods via reflection.

**Root Cause:**
Tests coupled to implementation details — asserting *how* something does its work instead of *what* it produces.

**Fix:**
```java
// BRITTLE — tests implementation detail (internal method call order)
@Test
void registers_event_after_save() {
    verify(orderRepository).save(any());
    verify(eventBus).publish(any()); // ordering and internals exposed
}

// ROBUST — tests observable outcome
@Test
void placing_order_publishes_confirmation_event() {
    orderService.place(request);

    ArgumentCaptor<OrderEvent> captor = ArgumentCaptor.forClass(OrderEvent.class);
    verify(eventBus).publish(captor.capture());
    assertThat(captor.getValue().type()).isEqualTo(ORDER_PLACED);
}

// EVEN BETTER — test via the public contract; skip verification entirely
@Test
void placed_order_can_be_retrieved() {
    UUID orderId = orderService.place(request);
    Order order = orderRepository.findById(orderId).orElseThrow();
    assertThat(order.status()).isEqualTo(CONFIRMED);
}
```

---

## Issue Type 2: Flaky Tests Due to Time Dependency

**Symptoms:** Tests pass locally, fail in CI at certain times of day. A test `expiry_within_24_hours_is_valid` fails just before midnight. A "today's orders" test fails at New Year rollover.

**How to Identify:**
- Look for `new Date()`, `LocalDate.now()`, `Instant.now()`, `System.currentTimeMillis()` in production classes.
- Run the test at a simulated time near midnight/year-end to reproduce.

**Fix — inject a `Clock`:**
```java
// Production class
public class SubscriptionValidator {
    private final Clock clock; // injected — never uses Instant.now() directly

    public boolean isActive(Subscription sub) {
        return sub.expiresAt().isAfter(clock.instant());
    }
}

// Spring config
@Bean
public Clock clock() {
    return Clock.systemUTC(); // real clock in production
}

// Unit test — fully deterministic
@Test
void active_subscription_is_valid() {
    Clock fixed = Clock.fixed(Instant.parse("2025-06-01T12:00:00Z"), UTC);
    SubscriptionValidator validator = new SubscriptionValidator(fixed);

    Subscription active = Subscription.of(Instant.parse("2025-12-31T23:59:59Z"));
    assertThat(validator.isActive(active)).isTrue();
}

@Test
void expired_subscription_is_invalid() {
    Clock fixed = Clock.fixed(Instant.parse("2025-06-01T12:00:00Z"), UTC);
    SubscriptionValidator validator = new SubscriptionValidator(fixed);

    Subscription expired = Subscription.of(Instant.parse("2025-01-01T00:00:00Z"));
    assertThat(validator.isActive(expired)).isFalse();
}
```

---

## Issue Type 3: Meaningless Test Names Slowing Down Debug

**Symptoms:** A CI failure shows `testMethod1()`, `test_happy_path()`, or `PROCESS_fail()`. It takes 5 minutes to understand what the test was checking before even starting to debug.

**How to Identify:**
- grep test names: `grep -r "@Test" src/test | grep -v "@DisplayName"` — any without `@DisplayName` and a bad name is a candidate.

**Fix:**
```java
// BAD names
@Test void testCalculate() {}
@Test void test_1() {}
@Test void shouldWork() {}

// GOOD names — self-describing
@Test
@DisplayName("total includes 20% VAT for UK customers")
void total_includes_vat_for_uk_customers() {}

@Test
@DisplayName("null order ID throws IllegalArgumentException")
void null_order_id_throws_IllegalArgumentException() {}
```

Configure Surefire to include `@DisplayName` in reports:
```xml
<plugin>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <statelessTestsetReporter implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5Xml30StatelessReporter">
            <usePhrasedTestCaseMethodName>true</usePhrasedTestCaseMethodName>
        </statelessTestsetReporter>
    </configuration>
</plugin>
```

---

## Issue Type 4: assertThrows Not Actually Testing the Message

**Symptoms:** `assertThrows(IllegalArgumentException.class, ...)` passes even when the wrong exception message is returned, masking bugs in error messaging.

**Fix:**
```java
// WEAK — only checks type, not message
assertThrows(IllegalArgumentException.class,
    () -> validator.validate(null));

// STRONG — checks type AND message content
assertThatThrownBy(() -> validator.validate(null))
    .isInstanceOf(IllegalArgumentException.class)
    .hasMessageContaining("input must not be null")
    .hasNoCause();
```

---

## Issue Type 5: Tests Relying on Execution Order

**Symptoms:** Running the full suite passes; running a single test fails. Or the suite fails when Maven runs with a different JVM seed.

**How to Detect:**
```java
// Add to suspect test class to expose ordering issues
@TestMethodOrder(MethodOrderer.Random.class)
class SuspectTest { ... }
```

**Fix — make tests independent:**
```java
// BAD — relies on order
static List<Order> createdOrders = new ArrayList<>(); // shared across tests

@Test void create_order() { createdOrders.add(new Order()); }
@Test void verify_order_count() { assertThat(createdOrders).hasSize(1); } // breaks in isolation

// GOOD — independent
@Test
void create_and_verify_order_count() {
    List<Order> orders = new ArrayList<>();
    orders.add(new Order());
    assertThat(orders).hasSize(1);
}
```

---

## Interview Checkpoints

1. How do you identify that a test is testing implementation instead of behavior?
2. What is the safest way to handle `Instant.now()` in a production class you want to unit test?
3. Why does test naming matter in a 300-test suite?
