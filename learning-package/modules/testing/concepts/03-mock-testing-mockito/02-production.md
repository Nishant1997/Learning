# Mock Testing with Mockito — Production Issues

---

## Issue Type 1: Mocks That Hide Real Bugs

**Symptoms:** Tests pass with mocks. Real integration fails. The mock returns a value that the real implementation never returns. A bug in a collaborator goes undetected for weeks.

**How to Identify:**
- Mocks that return values the real object cannot produce (e.g., `willReturn(Optional.empty())` when the real DB never returns empty for that ID).
- A test that passes despite the production code having a NullPointerException because the mock returns a non-null value the integration never sends.

**Root Cause:**
Mocks are contracts you write yourself — if they don't reflect the real collaborator's behavior, they give false confidence.

**Fix — Use fakes for critical collaborators:**
```java
// Problematic mock with unrealistic stub
given(paymentGateway.charge(any()))
    .willReturn(new PaymentResult("txn-123", SUCCESS)); // never fails

// Better: in-memory fake that has real behavior and can fail
class FakePaymentGateway implements PaymentGateway {
    private final Map<String, PaymentResult> results = new HashMap<>();
    private boolean shouldFail = false;

    public void willFailNext() { this.shouldFail = true; }
    public void addResult(String customerId, PaymentResult r) { results.put(customerId, r); }

    @Override
    public PaymentResult charge(String customerId, Money amount) {
        if (shouldFail) {
            shouldFail = false;
            throw new GatewayException("network timeout");
        }
        return results.getOrDefault(customerId, PaymentResult.declined("no card on file"));
    }
}
```

---

## Issue Type 2: Strict Stubbing Failures ("Unnecessary Stubbing")

**Symptoms:** Test fails with `org.mockito.exceptions.misusing.UnnecessaryStubbingException` even though the test looks correct.

**How to Identify:**
- The stub was set up in `@BeforeEach` for a general scenario, but not every test in the class exercises that stub.
- A refactor made one code path unreachable, leaving stubs that can never be triggered.

**Fix — Keep stubs test-local:**
```java
// BAD: @BeforeEach stubs everything — most tests don't need all of them
@BeforeEach
void setUp() {
    given(userRepo.findById(1L)).willReturn(Optional.of(activeUser)); // only needed in 2 of 10 tests
    given(emailClient.send(any(), any())).willReturn(true);
}

// GOOD: stub only in the tests that need it
@Test
void confirmation_sent_to_active_user() {
    given(userRepo.findById(1L)).willReturn(Optional.of(activeUser));
    given(emailClient.send(any(), any())).willReturn(true);
    notificationService.notify(1L, "msg");
    verify(emailClient).send(anyString(), anyString());
}

// ALTERNATIVE for legitimate shared stubs: use @MockitoSettings(strictness = LENIENT) sparingly
```

---

## Issue Type 3: ArgumentCaptor Misuse Breaking Refactor Safety

**Symptoms:** Capturing 5 fields from a captured object and asserting each field individually. Any internal change to the object — adding a computed field, renaming a builder method — breaks the test even if external behavior is unchanged.

**Fix — Assert what matters, not everything:**
```java
// FRAGILE — captures and checks every internal field
ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
verify(auditLogger).record(captor.capture());
AuditEvent event = captor.getValue();
assertThat(event.action()).isEqualTo("ORDER_PLACED");
assertThat(event.actorId()).isEqualTo("user-1");
assertThat(event.schema()).isEqualTo("v2");  // internal field, not behavioral
assertThat(event.correlationId()).isNotNull();
assertThat(event.serverHostname()).isEqualTo("server-1"); // irrelevant

// ROBUST — assert only on what is semantically meaningful
assertThat(event.action()).isEqualTo("ORDER_PLACED");
assertThat(event.actorId()).isEqualTo(request.customerId());
// Skip internal fields that can change without behavioral impact
```

---

## Issue Type 4: Verification-Heavy Tests That Break on Harmless Refactors

**Symptoms:** Renaming a private helper that delegates to the same public interface breaks many tests. Moving logic between two services breaks their respective test suites even though the overall behavior is identical.

**Root Cause:**
Every `verify()` is a coupling point to the implementation. Too many verifications make tests brittle.

**Rule:**
- Stub: set up what the test needs to proceed.
- Verify: only when an interaction (side effect) IS the behavior you're testing.

```java
// BRITTLE — verifies internal steps
@Test
void order_placement_internals() {
    orderService.place(request);
    verify(inventoryLock).acquire(request.items());      // internal step
    verify(pricingEngine).calculate(request.items());    // internal step
    verify(orderRepository).save(any());                 // internal step
    verify(eventPublisher).publish(any(OrderEvent.class)); // the real behavior
}

// ROBUST — only verifies observable, contractual behavior
@Test
void placing_order_publishes_order_event() {
    orderService.place(request);
    ArgumentCaptor<OrderEvent> captor = ArgumentCaptor.forClass(OrderEvent.class);
    verify(eventPublisher).publish(captor.capture());
    assertThat(captor.getValue().type()).isEqualTo(ORDER_PLACED);
}
```

---

## Issue Type 5: Mocking Third-Party Classes You Don't Own

**Symptoms:** `given(httpClient.send(any(), any())).willReturn(...)` — mocking deep into third-party HTTP client libraries. When the library upgrades, the mocks break because signatures changed.

**Fix — wrap third-party classes in your own adapter:**
```java
// Own-your-boundary adapter
public interface PaymentGatewayClient {
    GatewayResponse charge(GatewayChargeRequest request);
}

@Component
public class StripePaymentClient implements PaymentGatewayClient {
    private final Stripe stripeClient; // real Stripe SDK

    @Override
    public GatewayResponse charge(GatewayChargeRequest request) {
        // translate and call Stripe SDK
    }
}

// Test: mock YOUR interface — not Stripe's
@Mock private PaymentGatewayClient gatewayClient;
```

---

## Interview Checkpoints

1. Why can mocks that always return success give false confidence in a test suite?
2. What causes `UnnecessaryStubbingException` and how do you fix it without weakening strict stubbing globally?
3. Why is it a smell to mock a third-party class directly?
