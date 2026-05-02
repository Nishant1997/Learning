# Mock Testing with Mockito — Practice Problems

## Problem 1: Replace Three Mocks with a Fake Repository

### Problem Statement
`OrderProcessingService` has tests that set up `orderRepository` with 5 different stubs across 8 test methods. The stub setup is more complex than the logic being tested.

Create an in-memory `FakeOrderRepository` implementing the `OrderRepository` interface, replace all 8 tests' mock setup with the fake, and remove the `@Mock OrderRepository` from the test class.

### Expected Approach Hint
- `FakeOrderRepository` stores orders in a `HashMap<UUID, Order>` internally.
- Implement `save(Order)`, `findById(UUID)`, `findByCustomerId(String)`, and `existsById(UUID)`.
- The fake should enforce the same nullability contracts as the real implementation.

### Acceptance Criteria
- Zero `@Mock`/`given(orderRepository...)` lines remain in the test class.
- All 8 tests pass with the fake.
- Edge case: `findById` returns `Optional.empty()` for missing IDs (not throw).

---

## Problem 2: ArgumentCaptor for a Complex Event

### Problem Statement
`UserRegistrationService.register(RegistrationRequest)` should publish a `UserRegisteredEvent` to `EventBus.publish(Event)`. The event must contain: `userId` (from the saved user), `email` (from request), `registeredAt` (non-null timestamp), and `source = "WEB"`.

Write a test that captures the published event and asserts all four fields. The test must also verify that the event was published exactly once.

### Expected Approach Hint
- Use `ArgumentCaptor<UserRegisteredEvent>`.
- Use `verify(eventBus, times(1)).publish(captor.capture())`.
- Assert each field on `captor.getValue()`.

### Acceptance Criteria
- Four separate assertions on the captured event.
- `verify` confirms exactly one publish call.
- If `userId` is null (user not saved), the test fails with a meaningful AssertJ message.

---

## Problem 3: Stub Exception and Verify Fallback

### Problem Statement
`ProductEnrichmentService.enrich(Product)` calls `MetadataClient.fetchMetadata(sku)`. When the client throws a `MetadataUnavailableException`, the service should log a warning and return the product unchanged (a graceful degradation). When the client succeeds, it should merge the metadata into the product.

Write tests for both paths using Mockito stubs and a `@Mock Logger`.

### Expected Approach Hint
- `given(metadataClient.fetchMetadata(sku)).willThrow(new MetadataUnavailableException(...))`.
- Verify `logger.warn(contains("metadata unavailable"))` for the degraded path.
- For the success path, assert that the enriched product has the metadata fields populated.

### Acceptance Criteria
- Degraded path: original product returned unchanged; warning logged exactly once.
- Success path: enriched product fields match the metadata returned by the stub.
- Both tests use `@ExtendWith(MockitoExtension.class)` with no Spring context.

---

## Problem 4: Spy to Verify Retry Logic

### Problem Statement
`RetryableEmailSender.send(String to, String body)` wraps an `EmailClient.send(to, body)` and retries up to 3 times on `TransientEmailException`. After 3 failures it throws `EmailDeliveryException`.

Use a `@Spy` on a `FakeEmailClient` (which you control) to verify:
1. On first-try success: client called once.
2. On fail-once-then-succeed: client called twice.
3. On three consecutive failures: `EmailDeliveryException` thrown after exactly 3 calls.

### Expected Approach Hint
- `FakeEmailClient` implements `EmailClient` with a counter.
- Use `doThrow(...).doThrow(...).doCallRealMethod().when(spy).send(...)` for the retry scenario.

### Acceptance Criteria
- Three test cases exist, each asserting call count via `verify(spy, times(n))`.
- The `EmailDeliveryException` test asserts the message contains the original exception cause.
- No Spring context used.

---

## Problem 5: Eliminate Verification Anti-Pattern

### Problem Statement
A test class for `OrderWorkflow` has 6 `verify()` calls in each test method: it verifies the validator, the inventory locker, the pricer, the saver, the mailer, and the event publisher — all for one `place(order)` call.

Identify which verifications are behavioral (they are the purpose of the operation) vs which are implementation details. Rewrite the tests to verify only behavioral interactions and assert on return values and state where possible.

### Expected Approach Hint
- Behavioral: the event was published, the confirmation email was sent.
- Implementation detail: the validator was called, the pricer calculated, the saver persisted.
- Use a `FakeOrderRepository` to check state instead of `verify(orderRepository.save(...))`.

### Acceptance Criteria
- Each test has at most 2 `verify()` calls.
- State-based assertions replace interaction assertions where possible.
- All 6 original test scenarios still provide meaningful coverage.
