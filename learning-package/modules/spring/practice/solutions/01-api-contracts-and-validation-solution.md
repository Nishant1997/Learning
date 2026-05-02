# Solution 01: API Contracts and Validation

## Problem Restatement
Build backward-compatible API evolution, enforce consistent error responses, and validate nested payloads deeply.

## Assumptions
1. Spring Boot 3.x, Java 21.
2. JSON over HTTP, versioning via additive fields (no breaking rename/removal in same major version).
3. Request id is passed as `X-Request-Id` and generated when missing.

## Use Cases
1. Mobile app version lag where old clients still consume existing response fields.
2. Frontend requiring one stable error envelope for all backend failures.
3. Complex checkout payloads where nested item validation must fail fast and clearly.

## Solution Design
1. Additive contract evolution:
- Only add optional response fields.
- Keep old fields until deprecation window closes.
- Add contract tests for both old and new consumers.

2. Unified error model:
- One schema: `code`, `message`, `requestId`, `fieldErrors`, `details`.
- Map validation/business/system errors in one place (`@RestControllerAdvice`).

3. Nested validation:
- Use `@Valid` at controller input and nested object/list boundaries.
- Return field-level paths such as `items[0].sku`.

## Coding Example
```java
public record CreateOrderRequest(
        @NotBlank String customerId,
        @Size(min = 1) List<@Valid LineItemRequest> items
) {}

public record LineItemRequest(
        @NotBlank String sku,
        @Min(1) int quantity
) {}

public record ApiError(
        String code,
        String message,
        String requestId,
        Map<String, String> fieldErrors,
        Map<String, Object> details
) {}

@RestControllerAdvice
class ApiErrorHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fields = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        DefaultMessageSourceResolvable::getDefaultMessage,
                        (a, b) -> a,
                        LinkedHashMap::new));
        return ResponseEntity.badRequest().body(new ApiError(
                "VALIDATION_FAILED",
                "Request validation failed",
                req.getHeader("X-Request-Id"),
                fields,
                Map.of()));
    }
}
```

## Test Strategy
1. Contract tests:
- Old payload still parses with newly added response fields.
- New payload includes new fields and old mandatory fields.

2. Validation tests:
- Nested payload with missing `items[0].sku` returns `VALIDATION_FAILED` and field path.

3. Error model tests:
- Business exception and validation exception produce same envelope shape.

## Observability
1. Metric: `api.validation.failures{endpoint=...,code=...}`.
2. Log fields: `requestId`, `endpoint`, `errorCode`, `httpStatus`.
3. Dashboard: 4xx rate, validation failure trend, error code distribution.

## Rollout and Rollback
1. Rollout:
- Deploy additive changes first.
- Enable new fields behind feature flag if needed.
- Canary check for 4xx and parse-error increase.

2. Rollback trigger:
- Client parse errors increase by >20% over baseline for 10 minutes.

3. Rollback action:
- Disable new fields flag.
- Keep unified error envelope unchanged to avoid additional breakage.
