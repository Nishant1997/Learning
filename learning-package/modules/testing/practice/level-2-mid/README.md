# Level 2 — Mid: Parameterized Tests, Fakes, and Slice Tests

## Focus

Write parameterized tests covering all business rule boundaries. Replace mocks with fakes for repository tests. Write `@WebMvcTest` tests asserting error contracts. Run basic `@DataJpaTest` against a real in-memory (or Testcontainers) database.

---

## Problems

1. Write a `@ParameterizedTest` with `@MethodSource` for `PricingEngine.calculate(order, customer)` covering five tiers of input — verify exact expected prices using `assertThat(...).isEqualByComparingTo(...)`.

2. Implement a `FakeOrderRepository` that stores orders in a `HashMap`. Rewrite a service test that was using `@MockBean OrderRepository` to use the fake instead — verify behavior not interactions.

3. Write a `@WebMvcTest` for `POST /users` that:
   - Returns 201 + Location header on valid input.
   - Returns 400 with `fieldErrors[0].field = "email"` when email is blank.
   - Returns 400 with `fieldErrors[0].field = "name"` when name is blank.

4. Write a `@DataJpaTest` for a custom `@Query` method `findByEmailIgnoreCase` — test with two users differing only in email case.

5. Write a test for a service that has a `Clock` dependency — inject a fixed `Clock` to test logic that depends on "today's date" without relying on the system clock.

---

## Completion Criteria

- Parameterized test covers at least 5 input/output pairs.
- Fake repository implements the same interface as the real one.
- `@WebMvcTest` imports `SecurityConfig` if security is enabled, or uses `@Import`.
- `@DataJpaTest` uses `TestEntityManager` for setup.
- Fixed clock injected via constructor — no static `LocalDate.now()` calls.
