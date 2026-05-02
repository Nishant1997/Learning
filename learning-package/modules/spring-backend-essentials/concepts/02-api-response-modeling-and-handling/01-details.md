# API Response Modeling and Handling - Details

## Why This Is Core
API response models are long-lived contracts. Good modeling prevents breaking changes and speeds client integration.

## Core Design Building Blocks
1. Success payload DTO
2. Metadata envelope (requestId, timestamp, pagination)
3. Standard error envelope
4. Versioning strategy

## Spring Methods and Classes You Must Know

### ResponseEntity
- `ResponseEntity.ok(body)`
- `ResponseEntity.status(HttpStatus.CREATED).body(body)`
- `ResponseEntity.noContent().build()`

### Exception Handling
- `@RestControllerAdvice`
- `@ExceptionHandler(ExceptionType.class)`
- `ResponseEntityExceptionHandler` override points

### Validation
- `@Valid` on request DTO
- `BindingResult` for validation detail extraction
- Bean Validation annotations (`@NotNull`, `@Pattern`, `@Size`)

### Pagination
- `Page<T>` and `Pageable`
- `Page.getContent()`, `getTotalElements()`, `getTotalPages()`

## Recommended Error Model
```json
{
  "code": "PAYMENT_VALIDATION_FAILED",
  "message": "Amount must be positive",
  "details": [{"field": "amount", "reason": "must be greater than 0"}],
  "requestId": "req-123"
}
```

## Backward Compatibility Rules
1. Add fields, do not rename/remove abruptly.
2. Avoid changing meaning of existing fields.
3. Use tolerant readers on clients.
4. Provide deprecation timeline and version docs.

## Anti-Patterns
- Returning entities directly from controllers.
- Inconsistent error formats across endpoints.
- Missing requestId in error responses.
- Optional semantics encoded as null without documentation.
