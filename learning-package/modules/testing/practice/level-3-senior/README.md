# Level 3 — Senior: Integration Tests, Contract, and Test Strategy

## Focus

Write full integration tests with Testcontainers. Write Kafka event tests. Write a consumer-driven Pact test. Design a complete test strategy for a feature. Diagnose and fix a flaky test.

---

## Problems

1. Write a `@DataJpaTest` + Testcontainers PostgreSQL test for a native SQL query that uses `ILIKE` — prove the test catches a bug that an H2 test would miss.

2. Write a `@SpringBootTest` + `@EmbeddedKafka` integration test that verifies `OrderService.cancelOrder()` publishes an `OrderCancelledEvent` to the `order-events` topic with the correct payload.

3. Write a Pact consumer test for `RefundClient.initiateRefund(refundRequest)` — define the contract with type matchers for `refundId` (string) and `status` (string pattern). Verify the client deserializes the response correctly.

4. A test intermittently fails because it inserts data and the `@Query` returns stale cached results. Diagnose and fix the test isolation issue (hint: `em.clear()` after flush).

5. Design (and implement) a test strategy for a new feature: `PUT /orders/{id}/items/{itemId}` updating item quantity. Produce at least: 1 unit test, 1 `@WebMvcTest` test, and 1 integration test. Write a comment explaining what each level covers and why.

---

## Completion Criteria

- Testcontainers PostgreSQL used (not H2) for the native query test.
- Kafka test uses `KafkaTestUtils.getRecords` with a maximum 10-second timeout.
- Pact test uses type matchers — no hard-coded values in the contract DSL.
- Flaky test fix explained with a comment identifying the root cause.
- Test strategy document (comment or README) identifies which behaviors belong at which test level.
