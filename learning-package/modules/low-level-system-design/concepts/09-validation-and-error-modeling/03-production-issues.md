# Production Issues - validation and error modeling

## Issue P1 - Silent Failure
Symptoms: operation fails but returns success.
Tasks: redesign explicit outcome contract.

## Issue P2 - Error Code Instability
Symptoms: same failure emits different codes by endpoint.
Tasks: centralize error taxonomy.

## Issue P3 - Validation Drift
Symptoms: one client path bypasses critical validation.
Tasks: enforce shared validation rules.

## Issue P4 - Exception Leak
Symptoms: internal stack traces exposed to clients.
Tasks: exception translation boundary.

## Issue P5 - Retry Storm
Symptoms: clients retry non-retriable errors.
Tasks: retriable classification and headers.

## Issue P6 - Partial Failure Ambiguity
Symptoms: unclear status after partial success.
Tasks: explicit state and compensation behavior.

## Issue P7 - Monitoring Blind Spot
Symptoms: no alerting on rising business error rates.
Tasks: error metrics and thresholds.

## Issue P8 - Post-incident Hardening
Symptoms: same validation bug reappears.
Tasks: regression tests and checklist enforcement.

## Exit Criteria
- Stable error contracts
- Clear retriable semantics
- Negative-path observability
