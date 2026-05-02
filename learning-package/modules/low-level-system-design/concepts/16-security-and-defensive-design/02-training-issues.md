# Training Issues - security and defensive design

## Purpose
Develop secure-by-design habits at object and API boundary levels.

## Level 1
### Issue 1.1 Input Defense Baseline
Design strict input validation and canonicalization for user profile updates.

### Issue 1.2 Authorization Baseline
Model ownership checks in use-case methods.

## Level 2
### Issue 2.1 Sensitive Data Handling
Prevent secrets/PII exposure in logs and object serialization.

### Issue 2.2 Secure Defaults
Design fail-closed policy paths for access checks.

## Level 3
### Issue 3.1 Idempotent Security Actions
Design retry-safe password reset/token consumption flow.

### Issue 3.2 Boundary Hardening
Add anti-corruption layer for untrusted external payloads.

## Level 4
### Issue 4.1 Privilege Escalation Test Suite
Create tests for horizontal and vertical access abuse attempts.

### Issue 4.2 Threat-Driven Refactor
Refactor module based on top threat findings.

## Level 5
### Issue 5.1 Interview Drill
Design secure order cancellation flow with policy and auditability.

## Output Required
- Threat assumptions
- Security controls map
- Authorization model
- Security test plan
