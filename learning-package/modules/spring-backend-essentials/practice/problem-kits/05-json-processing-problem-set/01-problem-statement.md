# Practice Problem Set: JSON Processing

## Problem 1: Tolerant Parsing With Unknown Fields

### Problem Statement
Your backend receives partner payloads with occasional extra fields that are not yet in your DTO. Current service fails deserialization and returns 400.

### Constraints
- 2k requests/sec
- Partner can add optional fields without notice
- Existing fields must still be strictly validated

### You Must Use
- Jackson `ObjectMapper`
- `FAIL_ON_UNKNOWN_PROPERTIES` decision
- DTO-level annotations for compatibility

### Tasks
1. Design parsing strategy that accepts unknown optional fields.
2. Keep required field validation strict.
3. Produce a consistent error response for invalid payloads.

### Expected Output
- Short design note
- DTO snippet with annotations
- Deserialization config snippet
- 3 test cases: valid old payload, valid new payload, invalid payload

---

## Problem 2: Money Precision Safety

### Problem Statement
Payment API uses `double` for amount and produces rounding mismatch in reconciliation jobs.

### Constraints
- Amount scale up to 2 decimal places
- Financial correctness required
- Historical payloads still exist

### You Must Use
- `BigDecimal`
- Validation constraints
- Explicit serialization behavior

### Tasks
1. Redesign request/response amount fields.
2. Define rounding and scale policy.
3. Prevent regression using contract tests.

### Expected Output
- New DTO definition
- Validation rules
- Example of correct and rejected payload

---

## Problem 3: Partial Update (PATCH-like)

### Problem Statement
Profile update endpoint should update only provided fields without nulling unspecified ones.

### Constraints
- Backward compatible request handling
- Null should mean explicit clear only when documented
- Must avoid entity corruption

### You Must Use
- Jackson `JsonNode` or `readerForUpdating`
- Explicit merge rules

### Tasks
1. Implement safe partial update strategy.
2. Define behavior for missing vs null fields.
3. Add tests for edge cases.

### Expected Output
- Merge algorithm steps
- Sample code snippet
- 4 test cases

---

## Problem 4: Large Payload Processing

### Problem Statement
Batch endpoint receives large JSON arrays and occasionally causes memory pressure.

### Constraints
- Payload size up to 20MB
- Process in under 3 seconds for normal volume
- Avoid high peak memory

### You Must Use
- Streaming approach concept (`JsonParser`) or chunked processing
- Input size guardrails

### Tasks
1. Choose full-binding vs streaming approach and justify.
2. Add limits and backpressure behavior.
3. Define observability metrics.

### Expected Output
- Architecture decision note
- Pseudocode for processing loop
- Metrics list (latency, failure count, size buckets)
