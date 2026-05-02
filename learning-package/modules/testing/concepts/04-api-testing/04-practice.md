# API Testing — Practice Problems

## Problem 1: Validate the 400 Error Response Contract

**Problem Statement**
You have a `POST /orders` endpoint that accepts an order creation request. The request requires `customerId` (non-blank) and `items` (non-empty list). Write `@WebMvcTest` tests that verify:
1. A request missing `customerId` returns `400` with an error body containing a `fieldErrors` array where one entry has `field: "customerId"` and a non-blank `message`.
2. A request with an empty `items` list returns `400` with `field: "items"` in the errors.
3. A completely valid request reaches the service layer (verify via mock).

**Expected Approach Hint**
Use `@WebMvcTest(OrderController.class)` + `@MockBean OrderService`. Send requests via `MockMvc.perform(post(...).contentType(APPLICATION_JSON).content(...))`. Use `jsonPath("$.fieldErrors[0].field")` style assertions against your error envelope. Define the envelope shape in a `@ControllerAdvice` that converts `MethodArgumentNotValidException`.

**Acceptance Criteria**
- Test class uses `@WebMvcTest`, not `@SpringBootTest`.
- Status codes are asserted exactly (not `is4xxClientError()`).
- `jsonPath` assertions verify at least the `field` key in each error entry.
- The valid-request test uses `verify(orderService).createOrder(any())` to confirm service was called.
- Zero `@SpyBean` or real DB beans loaded.

---

## Problem 2: Test Auth Boundaries For All Roles

**Problem Statement**
An `OrderController` has three endpoints with different role requirements:
- `GET /orders` — any authenticated user
- `POST /orders` — `ROLE_CUSTOMER` or `ROLE_ADMIN`
- `DELETE /admin/orders/{id}` — `ROLE_ADMIN` only

Write tests that verify:
1. Unauthenticated requests return `401` for all three.
2. A `ROLE_CUSTOMER` user can `GET` and `POST` but gets `403` on `DELETE`.
3. A `ROLE_ADMIN` user can call all three.

**Expected Approach Hint**
`@WebMvcTest` + `@Import(SecurityConfig.class)`. Use `@WithMockUser(roles = "CUSTOMER")` for role simulation. Parametrize the 401 check with `@MethodSource` over a stream of `(method, path)` pairs.

**Acceptance Criteria**
- `SecurityConfig` is explicitly imported.
- 401 check is a single `@ParameterizedTest` covering all 3 paths.
- Each role gets its own `@Nested` class or clearly separated test group.
- No production HTTP requests — all in-process via MockMvc.

---

## Problem 3: Assert Backward-Compatible Response Contract

**Problem Statement**
The `GET /orders/{id}` endpoint currently returns:
```json
{ "id": "...", "status": "CONFIRMED", "total": 99.99 }
```
A new version adds a `currency` field. Write tests ensuring:
1. The new version still contains `id`, `status`, `total` (backward compatible).
2. The `status` field is one of the valid enum strings (`PENDING`, `CONFIRMED`, `CANCELLED`).
3. `total` is a positive number.

A second scenario: a developer removes the `status` field by mistake. The test should fail.

**Expected Approach Hint**
Use `content().json(expectedJson, false)` (non-strict) for the forward-compat check — new fields allowed, old fields required. For the enum check use `jsonPath("$.status", anyOf(is("PENDING"), is("CONFIRMED"), is("CANCELLED")))`. Keep a golden file at `src/test/resources/expected/order-response-v1.json` and load it via `new String(getClass().getResourceAsStream(...).readAllBytes())`.

**Acceptance Criteria**
- Golden file exists in `test/resources/expected/`.
- Non-strict JSON comparison used so new fields don't break the test.
- Status enum values asserted explicitly.
- Removing `status` from the DTO causes the test to fail (verify by temporarily removing it).

---

## Problem 4: Simulate Downstream Timeout With WireMock

**Problem Statement**
Your `CheckoutService` calls an external `PaymentGatewayClient`. When the gateway takes more than 2 seconds to respond, `CheckoutService` should throw a `PaymentTimeoutException`. The `POST /checkout` endpoint must catch this and return `503 Service Unavailable`.

Write a test using `@SpringBootTest` + WireMock that:
1. Stubs the gateway with a 3-second delay.
2. Sends `POST /checkout` via MockMvc.
3. Asserts `503` and a body containing `"error": "payment_gateway_unavailable"`.

**Expected Approach Hint**
`@AutoConfigureWireMock(port = 0)` sets `${wiremock.server.port}`. Your `PaymentGatewayClient` base URL must read from that property. Use `stubFor(post(...).willReturn(aResponse().withFixedDelay(3000)))`. Wire timeout on the client should be 2 seconds, enforced via `RestTemplateBuilder.setConnectTimeout(...)`.

**Acceptance Criteria**
- Uses WireMock random port (no hardcoded port).
- Client timeout is >0ms and < stub delay, so timeout fires.
- Test verifies 503 status AND error body field.
- `@BeforeEach` resets WireMock stubs (no bleed between tests).
- No mocks — actual HTTP goes to WireMock.

---

## Problem 5: Contract Test for Pagination Response Envelope

**Problem Statement**
`GET /orders?page=0&size=10` must return a pagination envelope:
```json
{
  "content": [...],
  "page": 0,
  "size": 10,
  "totalElements": <number>,
  "totalPages": <number>,
  "first": true,
  "last": <boolean>
}
```
Write `@WebMvcTest` tests that verify:
1. Response with 3 items has `content` array of length 3.
2. `page` and `size` reflect the request parameters.
3. `first: true` when `page=0`.
4. `totalElements` is a non-negative integer.
5. Requesting `page=99` with only 3 total items sets `last: true`.

**Expected Approach Hint**
`@MockBean OrderService` returns `Page<OrderDto>` — use `PageImpl<>(items, PageRequest.of(0, 10), totalCount)`. Assert `jsonPath("$.content.length()").value(3)` and `jsonPath("$.first").value(true)`. For last-page scenario mock `PageImpl<>(emptyList(), PageRequest.of(99, 10), 3)` — `PageImpl.isLast()` will be true.

**Acceptance Criteria**
- Five distinct test methods, one per bullet above.
- `@WebMvcTest` slice only — no real DB or service.
- All 7 envelope fields asserted across the test suite (not all in one test).
- Parameterized test used for `(page, size) → (first, last)` boundary check if preferred.
