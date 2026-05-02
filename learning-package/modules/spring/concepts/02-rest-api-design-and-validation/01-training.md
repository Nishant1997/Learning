# REST API Design and Validation - Training

## Objective
Learn API design in Spring so you can implement clean contracts and evolve them safely.

## 1) Concepts You Must Understand

1. DTOs are contract objects; entities are persistence objects.
2. Validation should fail fast at the API boundary.
3. Error response shape must be consistent across endpoints.
4. API evolution should be additive by default to protect old clients.

## 2) Code: How To Use It

### A. Request/response DTO with validation
```java
public record CreateUserRequest(
	@NotBlank String name,
	@Email String email,
	@Size(min = 8, max = 64) String password
) {}

public record UserResponse(Long id, String name, String email) {}
```

### B. Controller using `@Valid` and `ResponseEntity`
```java
@RestController
@RequestMapping("/api/users")
public class UserController {

	@PostMapping
	public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
		UserResponse response = new UserResponse(1L, request.name(), request.email());
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}
}
```

### C. Centralized error handling
```java
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, Object> body = new HashMap<>();
		body.put("code", "VALIDATION_FAILED");
		body.put("message", "Request validation failed");
		return ResponseEntity.badRequest().body(body);
	}
}
```

## 3) Widely Used Methods and Annotations

Controller and mapping:
1. `@RestController`, `@RequestMapping`
2. `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`
3. `@PathVariable`, `@RequestParam`, `@RequestBody`

Validation and errors:
1. `@Valid`, `@NotNull`, `@NotBlank`, `@Size`, `@Pattern`, `@Email`
2. `@RestControllerAdvice`, `@ExceptionHandler`

Response building:
1. `ResponseEntity.ok(...)`
2. `ResponseEntity.status(...).body(...)`
3. `ResponseEntity.noContent().build()`

## 4) Recall Drills

1. Write a create endpoint with validation from memory.
2. Explain 400 vs 404 vs 409 with one example each.
3. Explain why returning entities directly is risky.
4. Explain one safe API evolution strategy.

## 5) References

1. Spring Web MVC Reference: https://docs.spring.io/spring-framework/reference/web/webmvc.html
2. Bean Validation (Jakarta): https://jakarta.ee/specifications/bean-validation/
3. Spring REST Error Handling: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html
