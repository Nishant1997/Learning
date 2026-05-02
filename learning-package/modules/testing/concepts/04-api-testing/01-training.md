# API Testing — Training

## What Is This

API testing validates the externally visible behavior of HTTP/gRPC endpoints — status codes, response shape, header contracts, authentication behavior, and error contracts. It sits above unit tests in the pyramid and below full integration tests: the Spring MVC stack is real, but the service layer is mocked.

The primary tool is `@WebMvcTest` with `MockMvc` for MVC slice tests. For black-box HTTP tests against a running server, use REST Assured or `TestRestTemplate`.

---

## When to Use `@WebMvcTest` vs `@SpringBootTest`

| Concern | `@WebMvcTest` | `@SpringBootTest` |
|---|---|---|
| Request mapping and routing | Yes | Yes |
| Validation error response shape | Yes | Yes |
| Filter and interceptor behavior | Yes | Yes |
| Security (auth, forbidden, unauthorized) | Yes (with `@WithMockUser`) | Yes |
| Full service + DB logic | No — mock the service | Yes |
| Startup time | Fast (~1s) | Slow (3-10s) |
| Use case | Contract + mapping | End-to-end flow |

---

## Core API at a Glance

| Class / Method | Purpose |
|---|---|
| `@WebMvcTest(SomeController.class)` | Load only MVC slice for one controller |
| `@MockBean SomeService` | Mock the service layer in a slice test |
| `MockMvc.perform(...)` | Execute a fake HTTP request |
| `get("/path")`, `post("/path")` | HTTP method builders |
| `content(json)`, `contentType(...)` | Set request body and content type |
| `header("key", "value")` | Add request header |
| `andExpect(status().isOk())` | Assert response status |
| `andExpect(jsonPath("$.field").value("x"))` | Assert JSON body field |
| `andExpect(header().string("key", "val"))` | Assert response header |
| `andDo(print())` | Print request/response to stdout |
| `@WithMockUser(roles = "ADMIN")` | Set authenticated user (Spring Security) |
| `@AutoConfigureMockMvc` | Add MockMvc to a `@SpringBootTest` |
| `RestAssuredMockMvc` | REST Assured fluent API with MockMvc |

---

## Code Examples

### A. Basic slice test — status and JSON body

```java
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired  private MockMvc mvc;
    @MockBean   private OrderService orderService;
    @MockBean   private OrderMapper orderMapper;

    @Test
    void get_order_by_id_returns_200_with_body() throws Exception {
        OrderDto dto = new OrderDto(UUID.randomUUID(), CONFIRMED, Money.of(99.99));
        given(orderService.findById(dto.id())).willReturn(Optional.of(dto));

        mvc.perform(get("/orders/{id}", dto.id())
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.total").value(99.99));
    }

    @Test
    void get_order_not_found_returns_404() throws Exception {
        UUID unknown = UUID.randomUUID();
        given(orderService.findById(unknown)).willReturn(Optional.empty());

        mvc.perform(get("/orders/{id}", unknown))
            .andExpect(status().isNotFound());
    }
}
```

### B. Validating the request body and error response contract

```java
@Test
void post_order_with_missing_required_fields_returns_400() throws Exception {
    String missingCustomerId = """
        {
          "items": [{"sku": "SKU-1", "qty": 1}]
        }
        """;

    mvc.perform(post("/orders")
            .contentType(APPLICATION_JSON)
            .content(missingCustomerId))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("customerId"))
        .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
}

@Test
void post_order_returns_201_with_location_header() throws Exception {
    UUID newId = UUID.randomUUID();
    given(orderService.createOrder(any())).willReturn(newId);

    mvc.perform(post("/orders")
            .contentType(APPLICATION_JSON)
            .content(validOrderJson()))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", containsString("/orders/" + newId)));
}
```

### C. Security — authentication and authorization

```java
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockBean OrderService orderService;

    @Test
    void unauthenticated_request_returns_401() throws Exception {
        mvc.perform(get("/orders"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customer_cannot_access_admin_endpoint() throws Exception {
        mvc.perform(delete("/admin/orders/all"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_can_delete_all_orders() throws Exception {
        mvc.perform(delete("/admin/orders/all"))
            .andExpect(status().isNoContent());
    }
}
```

### D. Testing content negotiation and headers

```java
@Test
void api_returns_correct_content_type_header() throws Exception {
    mvc.perform(get("/orders").accept(APPLICATION_JSON))
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));
}

@Test
void accept_xml_returns_406_not_acceptable() throws Exception {
    mvc.perform(get("/orders").accept(APPLICATION_XML))
        .andExpect(status().isNotAcceptable());
}
```

### E. REST Assured fluent style (black-box, running server)

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestAssured
class OrderApiTest {

    @Test
    void place_order_and_get_confirmation() {
        String location = given()
            .contentType(ContentType.JSON)
            .body(validOrderPayload())
        .when()
            .post("/orders")
        .then()
            .statusCode(201)
            .header("Location", notNullValue())
            .extract().header("Location");

        given()
            .accept(ContentType.JSON)
        .when()
            .get(location)
        .then()
            .statusCode(200)
            .body("status", equalTo("CONFIRMED"));
    }
}
```

---

## What to Assert in API Tests

1. **Status code** — exact code for every scenario (200, 201, 400, 401, 403, 404, 422, 500).
2. **Response body shape** — required fields exist and have correct types.
3. **Error contract** — error responses have consistent envelope (`code`, `message`, `fieldErrors`).
4. **Headers** — `Content-Type`, `Location`, `Cache-Control`, `X-Request-Id`.
5. **Auth boundaries** — 401 without token, 403 with wrong role.
6. **Backward compatibility** — existing fields never disappear or change type.

---

## Interview Checkpoints

1. What is the difference between `@WebMvcTest` and `@SpringBootTest` for API testing?
2. What makes an API test contract-stable vs brittle?
3. How do you test a security-protected endpoint in a slice test?
