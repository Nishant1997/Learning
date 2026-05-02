# Problem Set 04: Resilience and External Dependencies

## Problem 1: Retry Storm Scenario
Dependency slowdown causes retry amplification and request pile-up.

Tasks:
1. Define timeout and retry budget.
2. Add circuit breaker and fallback behavior.
3. Define alert thresholds and rollback trigger.

## Problem 2: Partial Dependency Outage
One dependency fails while others are healthy.

Tasks:
1. Define graceful degradation behavior.
2. Isolate dependency impact from core flow.
3. Define customer-facing error and recovery communication.

## Problem 3: Integration Test Confidence Gap
Mocks pass locally but production integration fails.

Tasks:
1. Define what must run against real dependencies.
2. Keep CI runtime balanced with confidence.
3. Add one failure-injection test case.
