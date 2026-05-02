# REST API Design and Validation — Practice Problems

## Problem 1: Validation at API Boundary

### Problem Statement
Implement a `POST /api/customers` endpoint. Required fields: name, email, phone. Invalid requests currently produce DB errors instead of clean 400 responses.

### Expected Approach Hint
- Define request DTO with Bean Validation annotations.
- Add `@Valid` on controller method parameter.
- Implement centralized validation error response in `@RestControllerAdvice`.

### Acceptance Criteria
- Invalid payload returns 400 with field-level errors.
- Valid payload returns 201 with typed response DTO.
- No DB constraint exception leaks to clients.

---

## Problem 2: Consistent Error Contract

### Problem Statement
Three controllers return different error body formats. Standardize all to `{ code, message, fieldErrors? }`.

### Expected Approach Hint
- Add one global `@RestControllerAdvice`.
- Handle validation, not found, and generic exception paths.

### Acceptance Criteria
- Every endpoint returns the same error envelope shape.
- Stack traces are never exposed in API responses.
- Existing tests updated for new contract.

---

## Problem 3: API Versioning for Breaking Changes

### Problem Statement
`/api/v1/orders` response has `orderId`. Product wants to rename it to `id` (breaking change). Design and implement migration safely.

### Expected Approach Hint
- Keep v1 stable.
- Create `/api/v2/orders` with new response shape.
- Add migration notes and sunset timeline.

### Acceptance Criteria
- v1 continues working unchanged.
- v2 exposes new field naming.
- Contract tests exist for both versions.

---

## Problem 4: DTO vs Entity Exposure

### Problem Statement
Controllers currently return JPA entities directly; serialization sometimes fails with lazy loading and exposes internal fields.

### Expected Approach Hint
- Introduce request/response DTOs.
- Add mapping layer (`Mapper` or service-level conversion).

### Acceptance Criteria
- No controller returns a JPA entity.
- Lazy-loading serialization failures are eliminated.
- API contract is stable even if entity schema changes.

---

## Problem 5: Thread Exhaustion Under Blocking Calls

### Problem Statement
A high-traffic endpoint makes a slow downstream call and saturates servlet threads.

### Expected Approach Hint
- Introduce timeout and resilience around downstream call.
- Consider WebClient/non-blocking path or virtual threads.

### Acceptance Criteria
- p95 latency remains stable under load test.
- Thread pool exhaustion no longer occurs.
- Error handling remains consistent.
