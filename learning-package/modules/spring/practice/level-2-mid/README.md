# Level 2 — Mid (2-5 years)

Focus: clean contracts, safe data access, and robust integration behavior.

## Problems

1. Refactor controller responses from entities to DTOs; add centralized `@RestControllerAdvice`.
2. Eliminate one N+1 query issue using `JOIN FETCH` or `@EntityGraph`.
3. Implement role + owner-based authorization (`@PreAuthorize`).
4. Add retry with jitter and circuit breaker for one downstream API.
5. Create a golden-signals dashboard for one service endpoint group.

## Completion Criteria

- Contract tests exist for critical endpoints.
- Query-count regression test added for one list endpoint.
- Security tests include 401, 403, and success paths.
- Resilience metrics are visible in Actuator/Prometheus.
