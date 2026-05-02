# Third-Party Libraries for Spring Backend - Training

## Stage 1: Library Basics
### Exercise A (Jackson)
- Deserialize request JSON to DTO
- Serialize response DTO
- Add unknown field tolerance

### Exercise B (Validator)
- Add validation annotations to request DTO
- Return standardized validation errors

### Exercise C (MapStruct)
- Map entity -> response DTO
- Map create request -> entity

## Stage 2: Reliability and Integration
### Exercise D (Resilience4j)
- Add retry + circuit breaker to downstream client
- Implement fallback response

### Exercise E (OpenFeign)
- Build typed HTTP client
- Add timeout and retry settings

### Exercise F (Flyway)
- Create V1 and V2 migration scripts
- Verify repeatable startup migration in dev

## Stage 3: Observability and Testing
### Exercise G (Micrometer)
- Count request failures by error code
- Record endpoint latency with tags

### Exercise H (OpenTelemetry)
- Add custom span around downstream calls
- Propagate trace context

### Exercise I (Testcontainers + WireMock)
- Use real Postgres for integration tests
- Stub third-party APIs deterministically

## Training Outcome
By the end, you should be able to explain:
1. Why each library is needed
2. The core APIs/annotations you used
3. What production issue each library prevents
