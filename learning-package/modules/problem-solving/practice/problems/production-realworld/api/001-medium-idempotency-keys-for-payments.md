# Problem: Idempotency Keys for Payment API

**Category:** API & Payments | **Difficulty:** Medium

## Problem Statement
Clients retry `POST /payments` on timeout. Duplicate requests create duplicate charges. Design idempotency-key support.

## Constraints
- 8k payment requests/sec
- Duplicate retries common on flaky mobile networks
- Must avoid double-charge

## Topics It Touches
- API design
- Idempotency
- Data consistency

## Concepts & Algorithms
- Idempotency key table with unique constraint
- Request fingerprint validation
- Cached response replay

## Solution Approach
1. Require `Idempotency-Key` header
2. Store key + request hash + response atomically
3. On retry with same key:
   - same hash: return stored response
   - different hash: 409 conflict
4. Expire keys after TTL (e.g., 24h)

## Follow-up Questions
1. Where to store key data for horizontal scale?
2. How to handle partial failures between DB and gateway?
