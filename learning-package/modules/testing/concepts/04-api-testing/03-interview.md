# API Testing — Interview Questions

## L1 — Fundamentals (Junior)

**Q1. What is `@WebMvcTest` and what does it load?**

`@WebMvcTest` is a Spring Boot test slice annotation that loads only the web layer: controllers, filters, `HandlerMethodArgumentResolver`, Jackson converters, and `@ControllerAdvice`. It does NOT load `@Service`, `@Repository`, or `@Component` beans, so you must `@MockBean` any dependencies the controller needs. It starts much faster than a full `@SpringBootTest`.

---

**Q2. How is `MockMvc` different from making real HTTP calls?**

`MockMvc` goes through the DispatcherServlet and the full Spring MVC pipeline (filters, argument resolvers, message converters, exception handlers, interceptors) without starting a real HTTP server. Assertions run in-process. `TestRestTemplate` or REST Assured with `webEnvironment = RANDOM_PORT` make real HTTP calls to an embedded Tomcat. MockMvc is faster; REST Assured is more production-representative.

---

**Q3. What does `andExpect(jsonPath("$.field").value("x"))` test?**

It parses the response body as JSON and evaluates the JSONPath expression `$.field`. If the resolved value equals `"x"` the assertion passes. JSONPath can navigate arrays (`$.items[0].name`), check existence (`$.errors`), and verify size (`$.items.length()`).

---

**Q4. How do you send a JSON request body with MockMvc?**

```java
mvc.perform(post("/orders")
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
        { "customerId": "C1", "items": [{"sku": "A", "qty": 1}] }
        """))
    .andExpect(status().isCreated());
```

You must set `contentType(APPLICATION_JSON)` or Spring will not invoke the `@RequestBody` deserializer.

---

**Q5. What is the difference between a 400 and a 422 status code?**

400 Bad Request means the request body is syntactically or structurally invalid — e.g., required field missing, wrong type, constraint violation caught by Bean Validation. 422 Unprocessable Entity means the body is well-formed and valid structurally, but the contained business rule cannot be satisfied — e.g., placing an order for an item that is out of stock. Both indicate a client error, but they signal different layers of failure.

---

## L2 — Intermediate

**Q6. Why does `@WebMvcTest` sometimes not enforce security, and how do you fix it?**

By default, `@WebMvcTest` scans `@Controller` beans but does NOT auto-import `@Configuration` classes like `SecurityConfig`. Without it, the security filter chain is absent, so every request goes through unauthenticated. Fix: annotate the test with `@Import(SecurityConfig.class)` or define a `TestSecurityConfig` that is auto-included via `spring.factories`. Then use `@WithMockUser` or `.with(jwt())` to set the authentication context.

---

**Q7. How do you avoid Spring context cache fragmentation in a large test suite?**

Every distinct combination of `@MockBean`, `@SpyBean`, `@Import`, and property overrides creates a unique context key. If each test class adds a different `@MockBean`, every class spins up a new application context. Solutions: (1) extract shared mocks to a base class so all subclasses share a single context. (2) Separate pure unit tests from slice tests — never add `@MockBean` to classes that don't need the web context. (3) Audit with Spring context cache stats (`-Dspring.test.context.cache.maxSize=...`).

---

**Q8. How do you assert that a POST endpoint returns a `Location` header?**

```java
mvc.perform(post("/orders").contentType(APPLICATION_JSON).content(json()))
    .andExpect(status().isCreated())
    .andExpect(header().string("Location", containsString("/orders/")));
```

The `Location` header must point to the created resource. This is part of the REST contract for 201 Created responses.

---

**Q9. What is `@AutoConfigureMockMvc` and when do you use it instead of `@WebMvcTest`?**

`@AutoConfigureMockMvc` adds a `MockMvc` bean to a full `@SpringBootTest`. Use it when you need the real service and repository layer active (end-to-end wiring test) but still want the convenience of MockMvc assertions rather than real HTTP. It is slower than `@WebMvcTest` because the entire context is loaded, but it lets you avoid `@MockBean` for services.

---

## L3 — Senior

**Q10. How do you write a WireMock-backed test to simulate a downstream service timeout?**

```java
@SpringBootTest
@AutoConfigureWireMock(port = 0)
class PaymentClientTest {

    @Autowired PaymentClient paymentClient;
    @Autowired WireMockServer wireMockServer;

    @Test
    void slow_gateway_triggers_fallback() {
        stubFor(post(urlEqualTo("/charge"))
            .willReturn(aResponse()
                .withFixedDelay(3_000)
                .withStatus(200)));

        assertThatThrownBy(() -> paymentClient.charge(someRequest()))
            .isInstanceOf(PaymentTimeoutException.class);
    }
}
```

`@AutoConfigureWireMock(port = 0)` starts WireMock on a random port and sets `${wiremock.server.port}` so your `RestTemplate`/`WebClient` base URL property picks it up automatically.

---

**Q11. How do you test that your API is backward-compatible after a DTO change?**

1. Keep a golden snapshot of the previous response body in `src/test/resources/expected/`.
2. Assert with `content().json(loadResource("expected/order-v1.json"), false)` — non-strict mode means new fields are allowed, but no existing field may be removed or change type.
3. Add a `@ParameterizedTest` over the representation versions the API must simultaneously support.
4. In a consumer-driven scheme (Pact), the consumer publishes a pact file; the provider test verifies it. Any breaking change fails the provider test before deployment.

---

**Q12. How do you parametrize MockMvc tests to cover all HTTP method + path security boundaries efficiently?**

```java
@ParameterizedTest
@MethodSource("securedEndpoints")
void unauthenticated_access_is_rejected(String method, String path) throws Exception {
    mvc.perform(request(HttpMethod.valueOf(method), path))
        .andExpect(status().isUnauthorized());
}

static Stream<Arguments> securedEndpoints() {
    return Stream.of(
        Arguments.of("GET",    "/orders"),
        Arguments.of("POST",   "/orders"),
        Arguments.of("DELETE", "/admin/orders/all")
    );
}
```

One parameterized test replaces N identical security tests and documents the security boundary matrix explicitly.

---

## L4 — Staff / Lead

**Q13. When should you choose a `@WebMvcTest` slice vs a full `@SpringBootTest` for API-layer tests, and how do you enforce this decision across a team?**

`@WebMvcTest` is the right default for testing the HTTP contract — routing, serialization, validation, auth boundaries, error envelope shape. It starts fast and isolates failures to the web layer. `@SpringBootTest` is correct when you need to verify that the wiring between controller, service, and repository is correct end-to-end — typically one smoke test per feature, not per controller method. Enforce the rule with a ArchUnit test: assert no `@SpringBootTest` class has more than N test methods (anything over 5 is likely testing HTTP contract details that belong in a slice test). Document the decision in `02-writing-standards.md` — the standard becomes the policy.

---

**Q14. How would you design a shared API test library for a microservices platform where 15 teams each own a service?**

1. Extract a `platform-test-support` JAR with: auth utilities (`@WithMockUser` factories for each role in the platform IAM), shared WireMock stub factories for common platform services (auth server, audit service), `jsonpath` matchers for the standard error envelope, and base `MvcSpec` abstract classes that configure the common context correctly.
2. Publish through an internal Maven registry. Each team depends on it at `test` scope.
3. The library enforces the envelope contract by providing `expectStandardErrorEnvelope()` helpers, making it easy to do the right thing.
4. Govern via a weekly breaking-change announcement channel — library is semver-versioned; majors are opt-in for teams.
