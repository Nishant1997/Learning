# API Response Modeling and Handling - Training

## Training Objective
Design stable API contracts and implement predictable response behavior.

## Stage 1: Basic Contract
### Exercise A
Create `UserResponse` DTO with:
- id
- name
- email
- createdAt

Return via `ResponseEntity.ok()`.

### Exercise B
Add envelope:
- data
- meta: requestId, timestamp

## Stage 2: Error Standardization
### Exercise C
Implement `@RestControllerAdvice` with uniform error payload.

Handle:
- validation errors
- not found
- generic exceptions

### Exercise D
Add `requestId` from header to every success and error response.

## Stage 3: Evolution
### Exercise E
Add new response field `role` while keeping old clients compatible.

### Exercise F
Introduce enum expansion (`PENDING_REVIEW`) safely.

## Self-Check
- Can you return consistent shape across all endpoints?
- Can clients parse errors without endpoint-specific code?
- Can you evolve response contract without breaking old consumers?
