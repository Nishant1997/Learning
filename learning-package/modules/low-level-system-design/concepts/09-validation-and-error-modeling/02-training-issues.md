# Training Issues - validation and error modeling

## Purpose
Learn to model expected business failures and unexpected technical faults clearly.

## Level 1
### Issue 1.1 Validation Map
Define boundary, domain, and policy validations for transfer workflow.

### Issue 1.2 Error Taxonomy
Create stable error codes for business outcomes.

## Level 2
### Issue 2.1 Result Type Design
Replace boolean/null outcomes with explicit result models.

### Issue 2.2 Exception Boundary
Define where exceptions are allowed and where they must be translated.

## Level 3
### Issue 3.1 Retry-safe Failures
Design retriable vs non-retriable error categories.

### Issue 3.2 Multi-Step Error Handling
Handle partial step failures with compensating behavior.

## Level 4
### Issue 4.1 Legacy Error Refactor
Normalize inconsistent error handling across modules.

### Issue 4.2 Test Matrix
Build test matrix covering negative paths and malformed input.

## Level 5
### Issue 5.1 Interview Drill
Design full error model for checkout with payment/inventory dependencies.

## Output Required
- Validation placement
- Error schema
- Translation rules
- Client contract implications
