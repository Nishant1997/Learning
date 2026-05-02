# REST API Design and Validation — Training

## What Is This

Spring MVC is the HTTP layer of a Spring Boot application. It maps incoming HTTP requests to controller methods, deserialises the request body into Java objects, validates them, executes business logic, and serialises the result back to JSON. The contract between your service and its callers is defined by the DTOs and response shapes your controllers expose.

---

## Where and Why to Use

| Situation | Approach |
|---|---|
| Expose CRUD operations over HTTP | `@RestController` with typed DTOs |
| Validate user input at the API boundary | `@Valid` + Bean Validation constraints |
| Return consistent error shapes | `@RestControllerAdvice` |
| API evolves while old clients stay working | Additive changes + versioning strategy |
| Internal service-to-service with tight contracts | Consider gRPC or OpenAPI-validated clients |

---

## Syntax at a Glance

| Annotation / Class | Purpose |
|---|---|
| `@RestController` | Marks class as REST controller; all methods write to response body |
| `@RequestMapping` | Base URL prefix for all methods in a class |
| `@GetMapping` / `@PostMapping` etc. | HTTP verb + path on a method |
| `@RequestBody` | Deserialise request body to a type |
| `@PathVariable` | Extract URI path segment |
| `@RequestParam` | Extract query string parameter |
| `@Valid` | Trigger Bean Validation on the argument |
| `@NotBlank` / `@NotNull` | Field constraints |
| `@Size(min, max)` | Length constraint |
| `@Pattern(regexp)` | Regex constraint |
| `@Email` | Email format constraint |
| `@RestControllerAdvice` | Global exception handler for all controllers |
| `@ExceptionHandler` | Maps an exception type to a handler method |
| `ResponseEntity<T>` | Full control over status code, headers, and body |
| `@ResponseStatus` | Shorthand status on a controller method or exception |
| `@JsonInclude(NON_NULL)` | Omit null fields from serialised JSON |

---

## Code Examples

### A. DTO with validation constraints
```java
public record CreateOrderRequest(
    @NotBlank(message = "customerId is required") String customerId,
    @NotEmpty List<@Valid LineItem> items,
    @NotNull @ValidCurrency String currency
) {}

public record LineItem(
    @NotBlank String productId,
    @Positive int quantity
) {}
```

### B. Controller with typed responses
```java
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse response = orderService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> get(@PathVariable String id) {
        return ResponseEntity.ok(orderService.get(id));
    }
}
```

### C. Centralised error handling
```java
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors()
            .stream()
            .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage));
        return ResponseEntity.badRequest()
            .body(new ErrorResponse("VALIDATION_FAILED", "Validation errors", fieldErrors));
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(OrderNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ErrorResponse("NOT_FOUND", ex.getMessage(), null));
    }
}
```

### D. Versioned controller
```java
@RestController
@RequestMapping("/v1/products")
public class ProductControllerV1 { ... }

@RestController
@RequestMapping("/v2/products")
public class ProductControllerV2 { ... }
```

---

## Problems It Solves

1. **No input validation** — without `@Valid`, invalid requests reach business logic or the database, causing corrupt data or cryptic SQL errors.
2. **Inconsistent error shapes** — without `@RestControllerAdvice`, each developer writes different error bodies; callers cannot parse them uniformly.
3. **Entity exposure** — returning JPA entities directly couples API shape to DB schema; adding a column changes client contracts silently.
4. **Broken clients on refactor** — without a DTO layer, renaming an internal field breaks all clients immediately with no migration window.
5. **Undocumented contracts** — without OpenAPI annotations, new developers must read controller code to understand the API.

---

## Methods and APIs

**ResponseEntity**
- `ResponseEntity.ok(body)` — 200 with body
- `ResponseEntity.status(HttpStatus.CREATED).body(body)` — custom status
- `ResponseEntity.noContent().build()` — 204 No Content
- `ResponseEntity.notFound().build()` — 404 No Body

**BindingResult / MethodArgumentNotValidException**
- `getFieldErrors()` → list of `FieldError`
- `FieldError.getField()` / `FieldError.getDefaultMessage()`

**Bean Validation constraints (jakarta.validation)**
- `@NotNull`, `@NotBlank`, `@NotEmpty` — null/empty checks
- `@Size(min, max)`, `@Length` — length bounds
- `@Min`, `@Max`, `@Positive`, `@PositiveOrZero` — numeric bounds
- `@Pattern(regexp)` — regex
- `@Email` — email format
- `@Valid` — cascade validation into nested objects

---

## Best Practices

1. **Never expose JPA entities from controllers** — always map to a DTO record. Entities have lazy relationships that cause serialisation failures outside a transaction.
2. **Define one consistent error response shape** — include `code`, `message`, and optional `fieldErrors`. Apply it everywhere via `@RestControllerAdvice`.
3. **Validate at the boundary** — put `@Valid` on `@RequestBody` parameters; never validate the same field twice deeper in the stack.
4. **Use additive API evolution** — add fields to responses before removing old ones; never remove a field until you confirm zero client usage.
5. **Keep controllers thin** — no business logic in controllers; delegate to the service layer immediately.

---

## Gotchas and Pitfalls

1. **`@Valid` missing from nested objects** — if a `List<LineItem>` field lacks `@Valid` on each element, nested constraints are silently skipped.
2. **Checked exception rollback** — throwing a checked exception from a service called in a controller does NOT trigger transaction rollback unless you add `rollbackFor`.
3. **`@RequestBody` + wrong Content-Type** — sending `application/x-www-form-urlencoded` when the endpoint expects `application/json` gives a 415 Unsupported Media Type, not a 400.
4. **Circular serialisation** — bidirectional JPA relationships without `@JsonIgnore` or `@JsonManagedReference`/`@JsonBackReference` cause infinite recursion and stack overflow.
5. **`@RestControllerAdvice` not found** — if the advice class is outside the component scan root, it is not registered and exceptions propagate unhandled.

---

## Recall Drills

1. Write a POST endpoint with request validation and 201 response from memory.
2. Explain why you never return a JPA entity from a controller.
3. Explain the flow from a 400 validation error to the JSON response body.
4. Name three situations where you would set a sunset header on a response.
5. Explain how `@RestControllerAdvice` and `@ExceptionHandler` work together.

---

## References

- Spring Web MVC: https://docs.spring.io/spring-framework/reference/web/webmvc.html
- Bean Validation: https://jakarta.ee/specifications/bean-validation/
- Spring Error Handling: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html
