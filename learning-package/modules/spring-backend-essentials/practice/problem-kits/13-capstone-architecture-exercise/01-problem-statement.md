# Capstone Exercise: Design a Production-Ready Order Service

## Objective
Use the full Spring backend library ecosystem to design a resilient order service.

## Requirements
- REST API with documented contracts
- Request validation and standardized errors
- DB persistence with migration strategy
- External provider integration with resilience policies
- Metrics, tracing, structured logging
- Async event publication and idempotent consumption
- Integration test strategy

## Constraints
- 10k req/sec peak
- 99.9 availability target
- Zero-downtime deploy

## Expected Submission
1. Library selection by concern area
2. API response and error contracts
3. Failure-mode matrix
4. Observability design
5. Test strategy and CI split
6. Rollout and rollback plan
