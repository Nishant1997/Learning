# Level 1 — Junior (0-2 years)

Focus: single-concept implementation confidence.

## Problems

1. Build a `POST /users` endpoint with request validation (`@Valid`, `@NotBlank`, `@Email`).
2. Create one service using constructor injection and one `@ConfigurationProperties` class.
3. Implement one JPA entity + repository + basic transaction-safe create operation.
4. Add JWT protection to one endpoint and keep `/actuator/health` public.
5. Add request correlation ID in logs using MDC and verify it appears on all logs.

## Completion Criteria

- All endpoints have basic tests.
- Validation errors return consistent 400 response shape.
- No field injection used.
- One dashboard panel shows request count + error rate.
