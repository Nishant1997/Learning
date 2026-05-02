# Mock Testing with Mockito — Training

## What Is This

Mockito lets you replace real collaborators with controlled doubles so unit tests stay isolated, fast, and deterministic. Mockito 5 (current) enables strict stubbing by default — unused stubs fail the test, preventing silent overspecification.

---

## When to Use Mocks

| Situation | Mock it? |
|---|---|
| External HTTP API, payment gateway, email provider | Yes |
| Database repository in a unit test | Yes |
| Clock or UUID provider | Yes — or use a real injected value |
| Another domain service in a unit test | Maybe — consider a fake instead |
| Simple value object or data class | No — instantiate the real thing |
| Utility with no side effects | No — call the real code |
| Costly operation (heavy computation, I/O) | Yes |

---

## Mockito API at a Glance

| API | Purpose |
|---|---|
| `@ExtendWith(MockitoExtension.class)` | Enables Mockito in JUnit 5 |
| `@Mock` | Creates a mock; all methods return defaults |
| `@Spy` | Wraps real object; can override individual methods |
| `@InjectMocks` | Instantiates SUT and injects `@Mock`/`@Spy` fields |
| `@Captor` | Creates an `ArgumentCaptor<T>` |
| `given(mock.method()).willReturn(value)` | Stub a method (BDDMockito style) |
| `given(mock.method()).willThrow(ex)` | Stub to throw an exception |
| `given(mock.method()).willAnswer(inv -> ...)` | Dynamic answer based on arguments |
| `verify(mock).method(args)` | Assert method was called |
| `verify(mock, times(n)).method(...)` | Assert exact call count |
| `verify(mock, never()).method(...)` | Assert method was never called |
| `verifyNoMoreInteractions(mock)` | Assert no other calls happened |
| `ArgumentCaptor.forClass(T.class)` | Capture argument for detailed assertion |
| `any()`, `eq(v)`, `anyString()` | Argument matchers for flexible stubbing |
| `@MockitoSettings(strictness = LENIENT)` | Relax strict stubbing for a test class |

---

## Code Examples

### A. Basic stub and verify (BDDMockito style — preferred)

```java
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private EmailClient emailClient;
    @Mock private UserRepository userRepository;
    @InjectMocks private NotificationService notificationService;

    @Test
    void send_notification_emails_active_user() {
        // Arrange
        User activeUser = User.of("alice@example.com", ACTIVE);
        given(userRepository.findById(42L)).willReturn(Optional.of(activeUser));

        // Act
        notificationService.notifyUser(42L, "Your order shipped");

        // Assert — verify the interaction
        verify(emailClient).send(eq("alice@example.com"), contains("Your order shipped"));
    }

    @Test
    void send_notification_skips_inactive_user() {
        given(userRepository.findById(99L))
            .willReturn(Optional.of(User.of("bob@example.com", INACTIVE)));

        notificationService.notifyUser(99L, "Promotion");

        verify(emailClient, never()).send(anyString(), anyString());
    }
}
```

### B. Argument captor for complex verification

```java
@Test
void audit_log_captures_correct_metadata() {
    given(orderRepository.save(any())).willReturn(savedOrder);

    orderService.place(createOrderRequest);

    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditLogger).record(captor.capture());

    AuditEvent event = captor.getValue();
    assertThat(event.action()).isEqualTo("ORDER_PLACED");
    assertThat(event.actorId()).isEqualTo(createOrderRequest.customerId());
    assertThat(event.timestamp()).isNotNull();
}
```

### C. Stubbing exceptions and error paths

```java
@Test
void payment_service_wraps_gateway_exception() {
    given(paymentGateway.charge(any()))
        .willThrow(new GatewayException("connection refused"));

    assertThatThrownBy(() -> paymentService.charge(chargeRequest))
        .isInstanceOf(PaymentProcessingException.class)
        .hasCauseInstanceOf(GatewayException.class)
        .hasMessageContaining("connection refused");
}
```

### D. Spy — partial mocking of a real object

```java
@Test
void retry_logic_calls_underlying_twice_on_first_failure() {
    RateLimiter realLimiter = new TokenBucketRateLimiter(10);
    RateLimiter spy = spy(realLimiter);

    // Override one method, keep the rest real
    doReturn(false).doCallRealMethod().when(spy).tryAcquire();

    boolean result = retryService.executeWithRetry(() -> spy.tryAcquire());

    assertThat(result).isTrue();
    verify(spy, times(2)).tryAcquire();
}
```

### E. Answer — dynamic stub responses

```java
@Test
void caches_result_and_returns_same_object_on_second_call() {
    AtomicInteger callCount = new AtomicInteger(0);

    given(productClient.fetch(anyString()))
        .willAnswer(inv -> {
            callCount.incrementAndGet();
            return new Product(inv.getArgument(0), BigDecimal.TEN);
        });

    Product first = productService.getProduct("SKU-1");
    Product second = productService.getProduct("SKU-1"); // cached

    assertThat(first).isSameAs(second);
    assertThat(callCount.get()).isEqualTo(1); // fetched only once
}
```

### F. Strict stubbing and lenient overrides

```java
// Default (Mockito 5): strict stubbing catches unused stubs
@ExtendWith(MockitoExtension.class)
class MyTest {
    // If you stub something and never call it → test fails → good smell!
}

// Lenient: for tests where stubbing for readability, not assertion
@Test
@MockitoSettings(strictness = Strictness.LENIENT)
void setup_for_multiple_scenarios() {
    given(repo.findAll()).willReturn(List.of(item1, item2, item3));
    // ... test only uses one
}
```

---

## Stubbing vs Verification — When to Use Each

| Situation | Use |
|---|---|
| Set up return value for the test to proceed | Stubbing |
| Verify a side effect is the purpose of the operation | Verification |
| Verify that a dangerous operation was NOT called | Verification (`never()`) |
| The return value is the whole point | Stubbing only |
| Event or audit record must be emitted | Captor + verify |
| Testing internal call order | Avoid — tests implementation, not behavior |

---

## Common Mockito Smells

1. **Long verify chains** — verifying 5 things in one test hides the actual purpose.
2. **Mock chains** — `given(a.b().c()).willReturn(x)` signals a Law of Demeter violation.
3. **Mocking value objects** — mock `User` when you can build a real `User`.
4. **Verifying every call** — not every interaction is a meaningful assertion.
5. **Mocking the class under test** — `@Spy` on the SUT to stub one method is usually a design smell.

---

## Interview Checkpoints

1. What is the difference between a stub and a mock?
2. When should you use an `ArgumentCaptor` instead of `eq()` in a verify?
3. Why does Mockito 5 use strict stubbing by default and what problem does that solve?
