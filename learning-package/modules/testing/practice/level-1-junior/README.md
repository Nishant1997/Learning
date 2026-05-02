# Level 1 — Junior: Testing Foundations

## Focus

Write correct, readable unit tests for simple classes. Use JUnit5 and AssertJ. Write basic mock tests with Mockito. Understand the AAA pattern. Know when to assert vs verify.

---

## Problems

1. Write three unit tests for a `CartService.addItem(item)` method: item added successfully, adding a null item throws `IllegalArgumentException`, adding a duplicate item increments quantity.

2. Write a unit test for `OrderValidator.validate(order)` that verifies validation fails when `customerId` is blank, using `assertThatThrownBy`.

3. Write a `@MockBean` test for `NotificationController` where the injected `NotificationService` returns an empty list — assert the response is 200 with an empty array.

4. Write a parameterized test for `DiscountCalculator.calculate(amount, tier)` using `@CsvSource` covering at least 4 tiers and boundary values.

5. Write a `@WebMvcTest` for `HealthController.GET /health` that returns `{ "status": "UP" }` — mock nothing, assert status 200 and body.

---

## Completion Criteria

- All tests follow the AAA pattern.
- No `System.out.println` or `e.printStackTrace()` in tests.
- Each test has a descriptive method name using `snake_case` that reads as a sentence.
- All assertions use AssertJ (no `assertTrue`, no `assertEquals`).
- Tests pass consistently — no flakiness.
