# Problem Set 01: API Contracts and Validation

## Problem 1: Backward-Compatible Response Evolution
Add new response fields without breaking old clients.

Tasks:
1. Define additive change strategy.
2. Define compatibility tests for old and new payloads.
3. Define rollback trigger based on client error-rate changes.

## Problem 2: Unified Error Model
Services return inconsistent errors and frontend parsing is brittle.

Tasks:
1. Define one error schema with stable error codes.
2. Map validation and business exceptions to consistent responses.
3. Include correlation/request id in all error responses.

## Problem 3: Validation Depth
Nested payload validation currently misses inner object constraints.

Tasks:
1. Design DTO validation for nested objects and lists.
2. Include field-level error details in response.
3. Add one negative-path test for malformed nested payload.
