# Answer Key: 02 Third-Party Library Architecture Choices

## Problem 1: Downstream instability
Correct stack baseline:
- HTTP client + resilience + metrics.
Expected essentials:
1. Timeout + retry caps + circuit breaker + bulkhead.
2. Retry only idempotent operations.
3. Alert on breaker-open and dependency latency.

## Problem 2: Integration test drift
Expected essentials:
1. Critical paths use real dependencies via containers.
2. External APIs stubbed where instability or cost is high.
3. Clear split between fast CI tests and full integration suite.

## Problem 3: API contract drift
Expected essentials:
1. Generated API contract with CI check.
2. Compatibility tests across versions.
3. Standardized schema examples for success and failure.

## Problem 4: Observability gaps
Expected essentials:
1. Golden signals defined (latency, traffic, errors, saturation).
2. Trace and log correlation strategy.
3. Dashboard plus actionable alert thresholds.

## Additional strict checks
- Alternative libraries discussed with rejection reasons.
- Operational risk clearly documented.
