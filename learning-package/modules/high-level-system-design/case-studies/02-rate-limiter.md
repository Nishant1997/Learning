# Rate Limiter

## Goal
Control request volume per tenant/user/IP to protect backend resources.

## Core Design
- Token bucket in Redis with Lua for atomic check+decrement.
- Multi-level limits: global, tenant, endpoint.

## APIs
- Gateway middleware intercepts request and enforces permit.

## Scaling Notes
- Use sharded Redis for high cardinality.
- Return `429` with `Retry-After`.
- Keep burst and steady-state limits separate.