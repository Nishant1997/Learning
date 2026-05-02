# Practice Problem Set: API Contracts and Responses

## Problem 1: Standard Error Envelope Across Services

### Problem Statement
Three services return different error shapes. Frontend has endpoint-specific parsing and fails on unknown cases.

### Constraints
- No breaking change for current clients
- Introduce consistency in 2 sprints
- Must include correlation/request ID

### You Must Use
- Global exception handler strategy
- Unified error DTO
- Version-safe rollout

### Tasks
1. Define a standard error schema.
2. Map validation, business, and system errors consistently.
3. Plan rollout without client breakage.

### Expected Output
- Error schema JSON example
- Mapping table (exception -> code)
- Migration plan

---

## Problem 2: Additive Response Evolution

### Problem Statement
You need to add `role` and `permissions` in user response while preserving old mobile app compatibility.

### Constraints
- Old app update lag: 3 months
- New fields optional for old clients
- Documentation must stay accurate

### You Must Use
- Backward-compatible contract strategy
- OpenAPI update plan

### Tasks
1. Propose additive contract approach.
2. Define deprecation and communication plan.
3. Add compatibility tests.

### Expected Output
- Before/after response examples
- Compatibility checklist
- Test matrix

---

## Problem 3: Pagination Contract Consistency

### Problem Statement
Different endpoints return inconsistent pagination fields (`page/size`, `offset/limit`, mixed names).

### Constraints
- 12 endpoints affected
- Existing consumers rely on current behavior
- Need one standardized format

### You Must Use
- Single pagination metadata contract
- Endpoint migration strategy

### Tasks
1. Design canonical pagination response metadata.
2. Plan migration and fallback behavior.
3. Define automated contract checks.

### Expected Output
- Canonical schema
- Migration phases
- CI checks

---

## Problem 4: Idempotent Create API

### Problem Statement
Network retries cause duplicate order creation.

### Constraints
- Requests can be retried by gateway and clients
- Duplicate creation must be prevented
- Throughput: 5k req/sec

### You Must Use
- Idempotency key approach
- Request fingerprint check

### Tasks
1. Design idempotency storage and lifecycle.
2. Define behavior for same key + different payload.
3. Define observability for duplicate prevention.

### Expected Output
- API behavior table
- Storage model
- Metrics list
