# Data Access and Transactions — Practice Problems

## Problem 1: N+1 Query Elimination

### Problem Statement
`GET /api/orders` returns 100 orders. DB logs show 1 query for orders and 100 additional queries for items.

### Expected Approach Hint
- Identify lazy association causing N+1.
- Use `JOIN FETCH` or `@EntityGraph`.

### Acceptance Criteria
- Query count reduced from ~101 to <=3 for the endpoint.
- Endpoint response remains functionally equivalent.
- Add a regression test that asserts query count.

---

## Problem 2: Transaction Boundary Placement

### Problem Statement
A service method calls two repositories. On failure between them, one repository commit remains.

### Expected Approach Hint
- Move `@Transactional` to service method.
- Ensure exception propagation triggers rollback.

### Acceptance Criteria
- Operation is atomic (all succeed or all rollback).
- Rollback behavior is verified with a test.
- No partial data remains after simulated failure.

---

## Problem 3: Checked Exception Rollback

### Problem Statement
A checked exception from payment adapter causes transaction commit unexpectedly.

### Expected Approach Hint
- Add `rollbackFor` for the checked exception OR convert to unchecked domain exception.

### Acceptance Criteria
- Checked exception path rolls back DB state.
- Test proves no data persisted on error.

---

## Problem 4: LazyInitializationException Fix

### Problem Statement
Controller returns entities and occasionally throws `LazyInitializationException`.

### Expected Approach Hint
- Disable open-in-view.
- Map entities to DTOs inside service transaction.

### Acceptance Criteria
- No `LazyInitializationException` at runtime.
- Controllers return only DTOs.
- `open-in-view` is explicitly configured and justified.

---

## Problem 5: Optimistic Locking Conflict Handling

### Problem Statement
Concurrent updates to cart cause `OptimisticLockException` and user-facing failures.

### Expected Approach Hint
- Add `@Version` to entity.
- Add bounded retry with backoff on optimistic locking exception.

### Acceptance Criteria
- Conflicts are retried safely (max attempts bounded).
- User receives clear error after retries exhausted.
- Metrics/logging capture conflict rate.
