# REST API Design and Validation — Production Issues

---

## Issue Type 1: Breaking API Changes Affecting Clients

**Symptoms:** After a deployment, clients crash, parse errors, or 400s spike. Undefined fields appear or expected fields disappear in responses.

**How to Identify:**
- Compare response schema before and after the deploy using stored contract tests.
- Search API gateway access logs for 4xx spikes shortly after deployment.
- Check client error logs for `JsonParseException`, `MissingFieldException`, or `UnrecognizedPropertyException`.

**Debug Steps:**
1. Diff the DTO record/class against the previous version: was a field removed or renamed?
2. Check if a Jackson serialisation config changed (`@JsonProperty` naming, `@JsonIgnore` added).
3. Check if a `@RequestBody` required field changed from optional to required.

**Fix / Mitigation:**
```java
// SAFE: Add new field alongside old, deprecate old
public record OrderResponse(
    String orderId,          // keep old field
    String id,               // add new field (same value)
    @Deprecated String legacyStatus,  // only remove after client migration
    String status
) {}

// UNSAFE: rename a field — immediate client break
// was: String orderId → changed to: String id (BAD, breaking)
```
```yaml
# Prevent accidental field removal via contract tests
# @WebMvcTest + asserting on specific JSON fields in every response test
```

---

## Issue Type 2: Validation Not Triggering / Silent Invalid Data

**Symptoms:** Invalid requests reach the database and cause SQL constraint violations, corrupt data, or downstream failures. Validation errors are not returned to the caller.

**How to Identify:**
- Check if `@Valid` is present on the `@RequestBody` parameter (not just on the DTO).
- Check if nested objects have `@Valid` on the field inside the parent DTO.
- Check if `spring-boot-starter-validation` is on the classpath.

**Debug Steps:**
1. Add a test: send an invalid request and assert 400 is returned. If it returns 200, `@Valid` is missing.
2. Check the `MethodArgumentNotValidException` handler: is it registered in `@RestControllerAdvice`?
3. Check if custom validators annotated with `@Constraint` are registered as Spring beans.

**Fix / Mitigation:**
```java
// MISSING @Valid — validation is silently skipped
@PostMapping
public ResponseEntity<OrderResponse> create(@RequestBody CreateOrderRequest request) { ... }

// CORRECT — @Valid triggers validation
@PostMapping
public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) { ... }

// NESTED — must annotate field to cascade validation
public record CreateOrderRequest(
    @NotBlank String customerId,
    @NotEmpty List<@Valid LineItem> items  // @Valid cascades into LineItem
) {}
```

---

## Issue Type 3: Inconsistent or Missing Error Responses

**Symptoms:** Some endpoints return `{"error": "..."}`, others return `{"message": "..."}`, others return a raw stack trace. Clients cannot parse errors uniformly. 500 errors leak internal class names.

**How to Identify:**
- Make deliberate invalid requests to all endpoints and compare the response bodies.
- Check if `@RestControllerAdvice` is registered (visible in `/actuator/beans`).
- Check for `server.error.include-stacktrace=always` in properties (should never be in production).

**Debug Steps:**
1. Search for any `@ExceptionHandler` defined inside individual controllers — these override the global advice for that controller.
2. Check if `BasicErrorController` (Spring Boot default) is still active for unhandled exceptions — it produces the whiteboard error page.

**Fix / Mitigation:**
```java
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors()
            .stream()
            .collect(Collectors.toMap(FieldError::getField, DefaultMessageSourceResolvable::getDefaultMessage));
        return ResponseEntity.badRequest()
            .body(new ErrorResponse("VALIDATION_FAILED", "Validation errors", fieldErrors));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Unhandled exception", ex);  // log full details server-side
        return ResponseEntity.internalServerError()
            .body(new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred", null));
        // NEVER return ex.getMessage() — may leak internals
    }
}
```
```yaml
server:
  error:
    include-stacktrace: never   # never expose stack traces in production responses
    include-message: never
```

---

## Issue Type 4: Thread Exhaustion Under Load

**Symptoms:** p99 latency spikes at high traffic. Requests queue up. Some requests timeout with no downstream errors logged (threads are just waiting). Tomcat thread pool exhaustion alert fires.

**How to Identify:**
- Check `/actuator/metrics/tomcat.threads.busy` vs `tomcat.threads.config.max`.
- Take a thread dump: most threads will be WAITING on HTTP calls to downstream services.
- Check downstream service latency — if it increased, your threads are blocked waiting for it.

**Debug Steps:**
1. Identify which endpoint / downstream call is blocking.
2. Measure downstream p99 latency — is it >100ms? That means your threads wait >100ms per request.
3. Check if `WebClient` (non-blocking) is used or `RestTemplate` (blocking).

**Fix / Mitigation:**
```yaml
# Quick mitigation: increase thread pool (buys time, not a fix)
server:
  tomcat:
    threads:
      max: 400

# Spring Boot 3.2+: enable virtual threads (correct fix for blocking I/O)
spring:
  threads:
    virtual:
      enabled: true
```
```java
// Long-term fix: switch to WebClient (non-blocking)
@Service
public class PaymentClient {
    private final WebClient webClient;

    public Mono<PaymentResult> charge(PaymentRequest request) {
        return webClient.post()
            .uri("/charge")
            .bodyValue(request)
            .retrieve()
            .bodyToMono(PaymentResult.class);
    }
}
```

---

## Issue Type 5: API Contract Drift (Undocumented Changes)

**Symptoms:** Frontend teams or third-party clients complain about "surprise" changes. No one knows what the current API shape is. New developers write clients that are already broken.

**How to Identify:**
- No OpenAPI spec in the repo (no `springdoc-openapi` dependency).
- No `@WebMvcTest` assertions on response structure.
- No schema contract tests (Pact, Spring Cloud Contract).

**Debug Steps:**
1. Check if SpringDoc is generating a spec: GET `/v3/api-docs`.
2. Check if spec is versioned with code (committed to repo).
3. Check if CI runs any contract tests.

**Fix / Mitigation:**
```java
// Add SpringDoc OpenAPI
// dependency: springdoc-openapi-starter-webmvc-ui
@Operation(summary = "Create an order")
@ApiResponse(responseCode = "201", description = "Order created",
    content = @Content(schema = @Schema(implementation = OrderResponse.class)))
@PostMapping
public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) { ... }
```
```java
// Contract test: assert on JSON structure, not just status code
@Test
void createOrder_returns201WithId() throws Exception {
    mockMvc.perform(post("/api/orders").contentType(APPLICATION_JSON).content(validRequest()))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.orderId").isNotEmpty())
        .andExpect(jsonPath("$.status").value("PENDING"));
}
```
