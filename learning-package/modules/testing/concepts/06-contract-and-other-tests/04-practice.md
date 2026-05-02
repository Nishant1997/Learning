# Contract, Performance, and Advanced Test Types — Practice Problems

## Problem 1: Write a Pact Consumer Test for an Order Client

**Problem Statement**
`CheckoutService` depends on `OrderServiceClient`, which calls `GET /orders/{id}`. Write a Pact consumer test that:
1. Defines a pact interaction: given state "order 123 exists", upon receiving `GET /orders/123`, the provider responds with 200 and a JSON body with `id` (string), `status` (one of `CONFIRMED|PENDING|CANCELLED`), and `total` (number).
2. Verifies that `OrderServiceClient` correctly maps the response to an `OrderDto`.
3. Generates and publishes a pact file.

**Expected Approach Hint**
Use `@ExtendWith(PactConsumerTestExt.class)`. Define a `@Pact(consumer = "checkout-service")` method using `PactDslWithProvider`. Use `LambdaDsl.newJsonBody(b -> ...)` with `stringType` and `numberType` matchers rather than exact values. The `@Test` annotated with `@PactTestFor(pactMethod = "...")` runs the actual client against the mock server.

**Acceptance Criteria**
- Uses type matchers, not exact value assertions in the pact DSL.
- `@Test` asserts on the deserialized `OrderDto` — not on the raw response.
- Pact file is generated in `target/pacts/`.
- Test is in the consumer service module, not the provider module.
- Valid state string used in `given(...)`.

---

## Problem 2: Improve a Test Suite With a Mutation Score < 50%

**Problem Statement**
`DiscountCalculator` has three rules:
- Orders over $100 get 10% discount.
- Gold customers get an additional 5% on top.
- Discount is capped at 20% total.

You have three existing tests that give 85% line coverage. Run Pitest and find that:
- The `>= 100` boundary mutant survives (changed to `> 100`).
- The 20% cap mutant survives (changed to 25%).
- The Gold customer additional 5% mutant survives.

Write the three missing tests that kill these mutants and bring mutation score to 90%+.

**Expected Approach Hint**
For boundary mutations, test the exact threshold value: `amount = 100.00` and `amount = 99.99`. For the cap, test an input where combined discounts would exceed 20% without the cap. Use `@ParameterizedTest` with `@CsvSource` for the clean boundary table.

**Acceptance Criteria**
- Three new test methods target the three surviving mutants.
- Each test asserts a specific numeric value (no `isNotNull()`, no `isTrue()`).
- Boundary at `99.99` and `100.00` covered by separate assertions.
- Cap test uses a Gold customer with an order >= $100 and verifies exactly 20% discount.
- After adding these tests, zero boundary/cap/additional-discount mutants survive.

---

## Problem 3: Write a JMH Benchmark for JSON Serialization

**Problem Statement**
Your team suspects `OrderDto` serialization is a bottleneck (it runs on every API response). Write a JMH benchmark that:
1. Measures average time (in microseconds) to serialize an `OrderDto` to a JSON string via Jackson's `ObjectMapper`.
2. Compares two configurations: default `ObjectMapper` vs one pre-configured with `findAndRegisterModules()`.
3. Uses correct warmup (5 iterations) and measurement (10 iterations) settings.
4. Forks 1 JVM to get a clean measurement.

**Expected Approach Hint**
Define two `@State(Scope.Thread)` benchmark methods, each with its own `@Setup`. Use `@BenchmarkMode(Mode.AverageTime)` and `@OutputTimeUnit(TimeUnit.MICROSECONDS)`. The `@Benchmark` method must return the serialized string (not `void`) so JMH cannot eliminate it as dead code.

**Acceptance Criteria**
- `@Fork(1)` present.
- `@Warmup(iterations = 5, time = 1)` present.
- `@Measurement(iterations = 10, time = 1)` present.
- Returns `String`, not `void`.
- Two benchmark methods for comparison.
- No assertions inside the benchmark (pure measurement only).

---

## Problem 4: Write a Smoke Test Suite for a Deployed Service

**Problem Statement**
Write a smoke test suite for `OrderService` that:
1. Reads the base URL from an environment variable `SMOKE_BASE_URL` (default `http://localhost:8080`).
2. Asserts `/actuator/health` returns `200` and body contains `"status":"UP"`.
3. Asserts `/actuator/info` returns `200` and body contains a `"version"` key.
4. Asserts `GET /orders` with no auth returns `401`.
5. Can be run with `mvn test -DSMOKE_BASE_URL=https://staging.example.com`.

**Expected Approach Hint**
Use `@SpringBootTest(webEnvironment = NONE)` — no embedded server. Inject base URL via `@Value("${SMOKE_BASE_URL:http://localhost:8080}")`. Use `RestTemplate` to make real HTTP calls to the configured URL. This test suite runs AFTER deployment in CI, not during the build.

**Acceptance Criteria**
- `webEnvironment = NONE` so no embedded server starts.
- Base URL is read from `SMOKE_BASE_URL` property with a localhost fallback.
- Four test methods: health, info, unauthenticated orders.
- Zero `@MockBean` — these are black-box tests against a real server.
- Tests are in a separate Maven module (`smoke-tests`) or tagged with `@Tag("smoke")`.

---

## Problem 5: Design a Test Strategy for a New Feature End-to-End

**Problem Statement**
You are building a "cancellation" feature: `POST /orders/{id}/cancel` cancels an order if it is in `PENDING` or `CONFIRMED` state. It:
1. Validates the state transition is legal.
2. Persists the new `CANCELLED` state.
3. Publishes an `OrderCancelledEvent` to Kafka.
4. Calls an external `RefundService` HTTP endpoint.

Design (with brief code sketches) what tests you would write at each layer:
- Unit test
- API slice test
- Integration test
- Contract test

**Expected Approach Hint**
- Unit test: `CancellationPolicy.canCancel(status)` — no Spring, no I/O.
- API test: `@WebMvcTest` — 200 for valid state, 422 for illegal transition, 404 for unknown order, 401 for unauthenticated.
- Integration test: `@SpringBootTest` + Testcontainers + `@EmbeddedKafka` — verifies DB update AND Kafka event.
- Contract test: Pact consumer test for `POST /refunds` call to `RefundService`.

**Acceptance Criteria**
- At least one code sketch per test type.
- Unit test has no Spring annotations.
- API test uses `@WebMvcTest`, not `@SpringBootTest`.
- Integration test verifies BOTH persistence and Kafka emission.
- Contract test uses Pact matchers (type-based, not value-based).
- Explains why each scenario belongs at that particular level.
