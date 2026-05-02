# API Testing — Production Issues

## Issue Type 1: Spring Context Cache Invalidation Slowing CI

**Symptoms**
- Full test suite takes 8–15 minutes when it should run in 2–3.
- CPU shows many JVM forks rather than one warm context per slice.
- Adding `@MockBean` to a shared base class causes ALL tests to get fresh contexts.

**How to Identify**
- Add `-Dspring.test.context.cache.maxSize=4` and watch cache stats in logs.
- Count how many unique context configurations exist via `ApplicationContextInitializer` logs.
- If each test class spins up a context, you have cache fragmentation.

**Root Cause**
Every combination of `@MockBean`, `@SpyBean`, and properties that differs from every other test creates a unique `MergedContextConfiguration` key. One extra `@MockBean` in a base class breaks the cache for the entire test hierarchy built from it.

**Fix**

```java
// BAD: @MockBean in a base class forces every subclass to get its own context
@WebMvcTest
abstract class BaseControllerTest {
    @MockBean AuditService auditService;  // ← pollutes every subclass context
}

// GOOD: extract to a single concrete test that needs it; use a shared factory
// that ALL WebMvcTest tests can inherit without extra @MockBean declarations
@ContextConfiguration(classes = TestSecurityConfig.class)
@WebMvcTest
abstract class BaseControllerTest {
    // No @MockBean here — let each subclass declare only what it needs
}
```

Group `@MockBean` declarations by context key: if 15 controller tests all mock the same 3 services, consolidate them into a single abstract class that already has those 3, so ALL 15 share one context.

---

## Issue Type 2: MockMvc Auth Failures — Security Not Active in Slice Test

**Symptoms**
- Test passes (200) when it should return 401/403.
- `@WithMockUser` has no effect — all requests hit controller without authentication.
- Works in production but test always returns the non-secured response.

**How to Identify**
- Add `andDo(print())` to see response body and auth headers in test output.
- Check if `SecurityConfig` is being loaded. If `@WebMvcTest` does not include it, security is disabled by default in the slice.
- Add a breakpoint to the security filter chain entry — it will not be hit.

**Root Cause**
`@WebMvcTest` loads only the web layer. `SecurityConfig` (being an `@Configuration` class) is NOT auto-included unless explicitly imported.

**Fix**

```java
// BAD: Security config not imported — endpoints are unprotected in test
@WebMvcTest(OrderController.class)
class OrderControllerTest { ... }

// GOOD: Import security config to get the filter chain active
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {

    @Test
    void unauthenticated_returns_401() throws Exception {
        mvc.perform(get("/orders"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customer_gets_own_orders() throws Exception {
        given(orderService.findForCustomer(any())).willReturn(List.of());
        mvc.perform(get("/orders"))
            .andExpect(status().isOk());
    }
}
```

---

## Issue Type 3: Coupling Tests to Response Field Implementation Details

**Symptoms**
- Tests fail every time a field is renamed in the DTO, even when the logic is unchanged.
- jsonPath assertions use full nested paths that break on small JSON restructuring.
- Serialization logic changes break unrelated tests.

**How to Identify**
- Find `jsonPath("$.data.order.items[0].price.amount")` style assertions — these are fragile nested paths.
- A single Jackson naming strategy change (snake_case vs camelCase) breaks dozens of tests.

**Root Cause**
Tests assert implementation details (exact JSON structure) rather than behavior (does the client receive the right semantic information).

**Fix**

```java
// BAD: fragile deep path
.andExpect(jsonPath("$.data.order.items[0].price.amount").value(99.99))

// GOOD: validate semantic content at the stable top level
.andExpect(jsonPath("$.status").value("CONFIRMED"))
.andExpect(jsonPath("$.total").value(99.99))

// BETTER for contracts: use JsonAssert for structural contract, not field-by-field
// Define an approved JSON schema file and assert against it:
.andExpect(content().json(loadResource("expected/order-response.json"), /*strict=*/ false));
```

Keep a `src/test/resources/expected/` directory with approved JSON snapshots. The `false` (non-strict) flag means extra fields are OK — only required fields must match.

---

## Issue Type 4: WireMock Server Port Conflicts and Slow Stub Resets

**Symptoms**
- Tests pass individually but fail with `Connection refused` when run together.
- WireMock stubs from one test bleed into another.
- Port 8089 already in use error during parallel test runs.

**How to Identify**
- Set WireMock to verbose mode: `wireMock.stubFor(...)` and check `/__admin/requests` endpoint.
- Count how many WireMock instances are created vs how many are shut down per test class.
- Run with `./mvnw test -pl :module -Dsurefire.forkCount=2` to trigger real parallel issues.

**Root Cause**
Multiple `WireMockServer` instances created per test class with fixed ports rather than dynamic ports. Stubs not reset with `@BeforeEach`.

**Fix**

```java
// BAD: fixed port, shared instance, stubs not reset
@SpringBootTest
class PaymentGatewayTest {
    static WireMockServer wireMock = new WireMockServer(8089);
    // No @BeforeEach reset
}

// GOOD: WireMock with random port injected into Spring context
@SpringBootTest
@AutoConfigureWireMock(port = 0)   // 0 = random available port
class PaymentGatewayTest {

    @Autowired WireMockServer wireMockServer;
    @Value("${wiremock.server.port}") int port; // auto-set by @AutoConfigureWireMock

    @BeforeEach
    void resetStubs() {
        wireMockServer.resetAll();
    }

    @Test
    void payment_gateway_timeout_returns_503() {
        stubFor(post(urlEqualTo("/payments"))
            .willReturn(aResponse()
                .withFixedDelay(5_000)  // simulate timeout
                .withStatus(200)));

        mvc.perform(post("/checkout").content(orderJson()))
            .andExpect(status().isServiceUnavailable());
    }
}
```

---

## Issue Type 5: Incorrect HTTP Status Codes Going Undetected

**Symptoms**
- 201 Created endpoint returns 200; tests pass because they only assert the body.
- 422 Unprocessable Entity and 400 Bad Request treated as interchangeable.
- PUT returns 200 instead of 204 — clients depend on this for idempotency detection.

**How to Identify**
- Search tests for `status().is2xxSuccessful()` — this hides incorrect specific codes.
- Check if `POST` create endpoints assert `status().isCreated()` and check for `Location` header.

**Root Cause**
Tests use broad matchers that pass for any 2xx, letting wrong status codes ship silently.

**Fix**

```java
// BAD: too broad
.andExpect(status().is2xxSuccessful())

// GOOD: exact status per operation
// POST create → 201 Created + Location
.andExpect(status().isCreated())
.andExpect(header().exists("Location"))

// PUT full replace → 200 OK or 204 No Content (pick one, be consistent)
.andExpect(status().isNoContent())

// DELETE → 204 No Content
.andExpect(status().isNoContent())

// POST with side effects, non-creation → 200 OK
.andExpect(status().isOk())

// Validation failure → 400 Bad Request (bean validation)
.andExpect(status().isBadRequest())

// Business rule violation (valid format but invalid semantics) → 422
.andExpect(status().isUnprocessableEntity())
```

---

## Interview Checkpoints

1. Why must API tests assert an exact status code rather than `is2xxSuccessful()`?
2. How do you prevent WireMock ports from conflicting in a parallel test run?
3. What is the security slice test loading problem and how do you solve it?
