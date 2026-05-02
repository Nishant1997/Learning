# Library Quick Reference - Training

## Objective
Become method-level fluent with the most-used Spring backend libraries.

## Training Plan

### Day 1: Jackson + Validator
Tasks:
1. Parse request JSON into DTO.
2. Add validation rules and return clean error payload.
3. Add unknown-field tolerant parsing.

### Day 2: MapStruct + API Contracts
Tasks:
1. Build entity-to-DTO mapper.
2. Add response envelope.
3. Add OpenAPI annotations and examples.

### Day 3: Feign + Resilience4j
Tasks:
1. Create Feign client for downstream service.
2. Add timeout/retry/circuit breaker.
3. Implement fallback and metric counters.

### Day 4: Flyway + Micrometer
Tasks:
1. Add migration scripts V1/V2.
2. Add endpoint latency and error metrics.
3. Define alert threshold suggestions.

### Day 5: OTel + Testcontainers + WireMock
Tasks:
1. Add a custom span around downstream call.
2. Write one Testcontainers DB integration test.
3. Write one WireMock external API test (success + failure case).

## Exit Criteria
You can explain for each library:
1. Core purpose
2. Top methods/annotations
3. One real production failure it prevents
