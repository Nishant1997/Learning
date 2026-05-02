# REST API Design and Validation - Production

## Common Production Failures
1. Breaking changes from renamed or removed JSON fields.
2. Inconsistent error envelopes across endpoints.
3. Validation present in code but not enforced on controller boundaries.

## Production Practices
1. Treat response shape as long-lived contract.
2. Standardize error model with code, message, details, and requestId.
3. Add compatibility tests for old and new payloads.
4. Document contracts with OpenAPI and keep examples current.

## Coding Examples

```java
public record CreateOrderRequest(
		@NotBlank String customerId,
		@Size(min = 1) List<@Valid LineItemRequest> items
) {}

public record ApiError(String code, String message, String requestId, Map<String, String> fieldErrors) {}

@RestController
@RequestMapping("/v1/orders")
class OrderController {
	private final OrderService orderService;

	OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@PostMapping
	ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(request));
	}
}
```

```java
@RestControllerAdvice
class ApiExceptionHandler {
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
		Map<String, String> fields = ex.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(FieldError::getField, DefaultMessageSourceResolvable::getDefaultMessage, (a, b) -> a));
		ApiError error = new ApiError("VALIDATION_FAILED", "Request validation failed", req.getHeader("X-Request-Id"), fields);
		return ResponseEntity.badRequest().body(error);
	}
}
```

Confidence Boost: With one request model and one global error envelope, clients trust your API behavior and debugging gets faster.

## Rollout Safety
1. Add fields first, deprecate later, remove last.
2. Use canary metrics for parse errors and 4xx spikes.
3. Define rollback trigger on client error-rate regression.

## Try It Yourself (15-20 min)
1. Add one required field and one optional field to a request DTO, then validate both behaviors.
2. Implement a single global error envelope for validation errors and verify response shape.
3. Write a compatibility test that ensures an existing client payload still succeeds.
