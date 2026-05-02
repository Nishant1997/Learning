# Integration Testing — Practice Problems

## Problem 1: Repository Query Validation With Real PostgreSQL

**Problem Statement**
`OrderRepository` has a custom JPQL query:
```java
@Query("SELECT o FROM Order o WHERE o.customerId = :cid AND o.status IN :statuses")
List<Order> findByCustomerAndStatuses(@Param("cid") UUID cid, @Param("statuses") List<Status> statuses);
```
Write a `@DataJpaTest` that verifies:
1. Returns only orders matching both `customerId` AND `status`.
2. Returns empty list when no matching orders exist.
3. Works correctly when the `statuses` list has multiple values.

**Expected Approach Hint**
Use `@DataJpaTest` + `@AutoConfigureTestDatabase(replace=NONE)` + Testcontainers PostgreSQL. Persist test data via `TestEntityManager.persistAndFlush(...)`. Call `em.clear()` before asserting to evict the first-level cache.

**Acceptance Criteria**
- Uses real PostgreSQL container, not H2.
- `@Transactional` on the test class so all data auto-rolls back after each test.
- `em.clear()` called before assertions to avoid reading from first-level cache.
- Three separate `@Test` methods for three scenarios.
- Container declared as `static @Container` field.

---

## Problem 2: Full Create-and-Read Flow Integration Test

**Problem Statement**
Your `OrderService.createOrder(command)` does three things: validates the command, saves via `OrderRepository`, and publishes an `OrderCreatedEvent` to an in-memory event publisher. Write a `@SpringBootTest` integration test that:
1. Calls `createOrder(command)` with a valid command.
2. Asserts the order is retrievable from the database with the correct fields.
3. Asserts the published event contains the correct order ID.

**Expected Approach Hint**
Use `@SpringBootTest` + Testcontainers. Inject a `TestApplicationEventListener` bean (annotated `@TestComponent`) that captures `OrderCreatedEvent`. After calling `createOrder`, assert `eventListener.getLastEvent().orderId()`. Use `@Sql` or `@AfterEach` cleanup.

**Acceptance Criteria**
- Full Spring context (`@SpringBootTest`) — no mocks of internal services.
- Real DB (Testcontainers PostgreSQL) — not H2.
- Test verifies both persistence AND event publishing.
- Data cleaned up after test so subsequent tests start from clean state.

---

## Problem 3: Kafka Event Publishing End-to-End Test

**Problem Statement**
`OrderService.createOrder()` publishes an `OrderCreatedEvent` to Kafka topic `order-events`. Write an integration test that:
1. Calls `createOrder`.
2. Polls the Kafka topic with a test consumer.
3. Asserts the consumed message deserializes to `OrderCreatedEvent` with the correct `orderId`, `customerId`, and `status`.
4. Asserts the message was produced to the correct partition key (order ID).

**Expected Approach Hint**
Use `@SpringBootTest` + `@EmbeddedKafka(partitions=1, topics={"order-events"})`. Configure a `KafkaConsumer<String, String>` in `@BeforeEach` with `KafkaTestUtils.consumerProps(...)`. Use `KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5))` to poll with a timeout. Deserialize the value from JSON.

**Acceptance Criteria**
- Uses `@EmbeddedKafka` (not a Testcontainers Kafka container).
- Consumer created fresh in `@BeforeEach`, closed in `@AfterEach`.
- Timeout for `getRecords` is at most 10 seconds.
- Asserts orderId, customerId, and status from the deserialized event.
- No `@MockBean` — real `KafkaTemplate` used.

---

## Problem 4: Flyway Migration Regression Test

**Problem Statement**
Your service has 5 Flyway migrations (`V1` through `V5`). V5 adds a `currency` column to the `orders` table and renames `amount` to `total_amount`. Write an integration test that:
1. Runs all 5 migrations against a fresh PostgreSQL container.
2. Asserts `orders` table has column `currency` of type `varchar`.
3. Asserts `orders` table does NOT have column `amount` (renamed).
4. Asserts `orders` table HAS column `total_amount`.

**Expected Approach Hint**
Use `@SpringBootTest` + Testcontainers. Set `spring.flyway.enabled=true` via `@DynamicPropertySource`. Inject `DataSource` and use `connection.getMetaData().getColumns(null, null, "orders", null)` to enumerate columns. Collect to a `Set<String>` and assert.

**Acceptance Criteria**
- Uses a fresh PostgreSQL container per test class (not reused).
- All 5 migrations run before assertions.
- Three separate assertions (currency present, amount absent, total_amount present).
- Test documents which migration version introduced each change via comments.

---

## Problem 5: Transaction Isolation — `REQUIRES_NEW` Data Visible After Rollback

**Problem Statement**
`AuditService.recordAuditEntry(entry)` uses `@Transactional(propagation = REQUIRES_NEW)`. It is called inside `OrderService.createOrder()`. Write an integration test that:
1. Calls `createOrder` wrapped in a test transaction that will be rolled back.
2. Asserts after rollback that NO order exists in the `orders` table.
3. Asserts that the audit entry DOES persist (because `REQUIRES_NEW` committed independently).
4. Cleans up the audit entry in `@AfterEach`.

**Expected Approach Hint**
Do NOT put `@Transactional` on the test class — the service uses `REQUIRES_NEW` which commits independently. Trigger a rollback by making `createOrder` throw after the audit write (use a mock for the event publisher to throw). Then query both tables directly via `JdbcTemplate`.

**Acceptance Criteria**
- Test explicitly demonstrates the `REQUIRES_NEW` commit behavior.
- Asserts orders table is empty after test (rolled back).
- Asserts audit table has 1 row (committed by `REQUIRES_NEW`).
- `@AfterEach` truncates the audit table.
- Comment in the test explains why test-level `@Transactional` is not used.
