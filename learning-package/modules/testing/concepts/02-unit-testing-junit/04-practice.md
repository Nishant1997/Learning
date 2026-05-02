# Unit Testing with JUnit 5 — Practice Problems

## Problem 1: Parameterize a Discount Calculation

### Problem Statement
A `LoyaltyDiscountService` applies different percentage discounts based on customer tier: Bronze 0%, Silver 5%, Gold 10%, Platinum 15%. Currently there are four separate test methods, one per tier.

Refactor to a single `@ParameterizedTest` using `@MethodSource` that covers all four tiers plus two edge-case inputs: a null tier and a negative subtotal.

### Expected Approach Hint
- Use `@ParameterizedTest(name = "tier {0} on {1} = {2}")` with `@MethodSource`.
- Add `assertThatThrownBy` for the null and negative cases.

### Acceptance Criteria
- All four tier scenarios covered by one parameterized test.
- Null tier and negative subtotal throw documented exceptions with assertions on message content.
- Test names in the report describe each scenario without reading the code.

---

## Problem 2: Make a Time-Dependent Class Testable

### Problem Statement
`TrialPeriodChecker.isTrialActive(User user)` calls `LocalDate.now()` directly to determine if the user's 14-day trial has expired. The class is currently untestable without manipulating system time.

Refactor the class to accept a `Clock` dependency, then write deterministic tests for: active trial, expired trial, exactly on the last day, and trial not yet started (future start date).

### Expected Approach Hint
- Replace `LocalDate.now()` with `LocalDate.now(clock)` where `clock` is constructor-injected.
- Use `Clock.fixed(instant, zone)` in tests.

### Acceptance Criteria
- Production class uses `Clock` injected via constructor.
- Spring `@Bean Clock clock()` defined for production.
- Four deterministic test cases, all passing without real time dependency.

---

## Problem 3: Test All Invalid Input Paths for a Validator

### Problem Statement
`AddressValidator.validate(Address address)` should return a `List<String>` of error messages. It should produce errors for: null address, blank street, blank city, blank country, invalid postcode format (must match `[A-Z]{1,2}[0-9]{1,2} [0-9][A-Z]{2}`). Happy path returns an empty list.

Write tests that cover every branch using named assertion cases.

### Expected Approach Hint
- Use `@ParameterizedTest` with a `@MethodSource` that returns both invalid and valid addresses.
- Use `assertThat(errors).containsExactly(...)` for each expected error message.
- Use `@Nested` to group valid vs invalid scenarios.

### Acceptance Criteria
- Every invalid field has its own named test scenario.
- Valid address returns empty error list.
- Postcode format test covers both valid format and three distinct invalid patterns.

---

## Problem 4: Test Exception Hierarchy and Cause Chain

### Problem Statement
`PaymentProcessor.charge(PaymentRequest)` wraps a `BankApiException` as a `PaymentException`. Tests only verify the outer exception type, missing the root cause chain.

Write tests that verify:
1. A successful charge returns a `PaymentReceipt` with a non-null transaction ID.
2. When the bank throws `BankApiException("card declined")`, a `PaymentException` is thrown with the bank exception as cause and message containing "declined".
3. When the bank throws a network exception, a `PaymentException` with `retryable = true` is produced.

### Expected Approach Hint
- Use `assertThatThrownBy(...).hasCauseInstanceOf(BankApiException.class).hasMessageContaining("declined")`.

### Acceptance Criteria
- All three scenarios have individual tests.
- Exception cause chain is verified, not just type.
- `retryable` flag on `PaymentException` is asserted.

---

## Problem 5: Nested Tests for Complex State Machine

### Problem Statement
`OrderWorkflow` manages status transitions: `PENDING → CONFIRMED → PROCESSING → SHIPPED → DELIVERED`. Each transition has guard rules (e.g., you cannot move from `PENDING` directly to `SHIPPED`). Invalid transitions throw `IllegalStateTransitionException`.

Organize tests using `@Nested` classes, one per starting state, covering both valid and invalid transitions.

### Expected Approach Hint
- Outer class: `OrderWorkflowTest`.
- Nested: `@Nested class WhenPending`, `@Nested class WhenConfirmed`, etc.
- Each nested class covers: valid transition succeeds, invalid transition throws exception with state information.

### Acceptance Criteria
- Each state has its own nested class.
- Every valid transition has a test asserting the resulting status.
- Every invalid transition has a test asserting both exception type and message content.
- No duplicated setup code — `@BeforeEach` in each `@Nested` class creates the appropriate pre-state.
