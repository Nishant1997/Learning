# Integration Testing — Production Issues

## Issue Type 1: Testcontainers Startup Making CI 10× Slower

**Symptoms**
- CI integration-test stage takes 12–20 minutes; locally it takes 2_minutes.
- Docker pull logs appear for every test class, not just once.
- Each test class starts and stops its own PostgreSQL container.

**How to Identify**
- Search test files for `new PostgreSQLContainer<>` — if it appears in `@BeforeAll` or as an instance field (not `static`), a new container starts per class.
- Count Docker `start/stop` events in CI logs: should be 1 per JVM run, not 1 per class.
- Add `System.out.println("container started: " + postgres.getMappedPort(5432))` and count occurrences.

**Root Cause**
Container declared as an instance field or `@BeforeAll` non-static setup. JUnit 5 lifecycle creates a new container for every test class.

**Fix**

```java
// BAD: new container per test class
@Testcontainers
class OrderRepoTest {
    @Container
    PostgreSQLContainer<?> postgres =    // ← instance field, restarts per class
        new PostgreSQLContainer<>("postgres:16");
}

// GOOD: static field — shared across all methods in a class; one start per class
@Testcontainers
class OrderRepoTest {
    @Container
    static PostgreSQLContainer<?> postgres =   // ← static = one container for all @Test methods
        new PostgreSQLContainer<>("postgres:16");
}

// BEST: shared base class — one container for the entire JVM run
abstract class IntegrationBase {
    static final PostgreSQLContainer<?> PG =
        new PostgreSQLContainer<>("postgres:16-alpine").withReuse(true);
    static {
        PG.start();
    }
    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
    }
}
```

Enable container reuse in `~/.testcontainers.properties`:
```properties
testcontainers.reuse.enable=true
```

---

## Issue Type 2: Test Data Leaking Between Integration Tests

**Symptoms**
- Test A inserts 3 rows; Test B asserts count = 0 but finds 3.
- Tests pass in isolation but fail when run together.
- Failures are non-deterministic — depend on test execution order.

**How to Identify**
- Run the failing test in isolation: it passes.
- Run both tests in the same class: B fails.
- Enable SQL logging (`spring.jpa.show-sql=true`) and trace which test inserts data.

**Root Cause**
`@SpringBootTest` tests do NOT auto-rollback after each test (unlike `@DataJpaTest` with `@Transactional`). Data inserted in one test persists to subsequent tests.

**Fix**

```java
// For @DataJpaTest: add @Transactional on the test class → auto-rollback after each @Test
@DataJpaTest
@Transactional
class OrderRepositoryTest { ... }

// For @SpringBootTest: use @Sql to delete test data after each test
@SpringBootTest
class OrderServiceIntegrationTest {

    @Test
    @Sql(scripts = "/sql/clear-orders.sql",
         executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void place_order_persists_with_correct_status() {
        ...
    }
}

// Alternative: truncate all test tables in a @BeforeEach via TestEntityManager or JdbcTemplate
@BeforeEach
void cleanup(@Autowired JdbcTemplate jdbc) {
    jdbc.execute("TRUNCATE TABLE orders, order_items RESTART IDENTITY CASCADE");
}
```

---

## Issue Type 3: `@DataJpaTest` Using H2 Instead of Production Database

**Symptoms**
- Tests pass in CI but a native PostgreSQL query (`::jsonb`, `array_agg`, `ILIKE`) fails in production.
- Flyway migrations use PostgreSQL-specific DDL that H2 cannot parse.
- Tests give false confidence because H2 silently accepts invalid JPQL.

**How to Identify**
- Check `application.properties` in `test/resources`: if it sets `spring.datasource.url=jdbc:h2:mem:`, you are using H2.
- Check if Flyway migrations use `::`, `jsonb`, or `CREATE INDEX CONCURRENTLY` — these fail on H2.
- A `@DataJpaTest` without `@AutoConfigureTestDatabase(replace=NONE)` auto-replaces with H2.

**Root Cause**
Spring Boot `@DataJpaTest` replaces the datasource with an embedded H2 DB by default, so the real database dialect and features are never exercised.

**Fix**

```java
// BAD: uses H2 silently
@DataJpaTest
class OrderRepositoryTest { ... }

// GOOD: opt out of replacement, use Testcontainers PostgreSQL
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class OrderRepositoryTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
    }

    @Test
    void json_search_query_uses_postgres_jsonb_operator() {
        // This query would silently pass on H2 but correctly tests PostgreSQL behavior
        List<Order> results = orderRepository.findByMetadataKey("source", "web");
        assertThat(results).isNotEmpty();
    }
}
```

---

## Issue Type 4: Spring Context Cache Miss Due to `@MockBean` in an Integration Test

**Symptoms**
- `@SpringBootTest` tests that have no `@MockBean` run fast (shared context).
- One test with `@MockBean SomeService` forces its own application context startup, doubling CI time.
- Context stats show 2+ unique contexts when 1 is expected.

**How to Identify**
- Enable `logging.level.org.springframework.test.context.cache=DEBUG` to see context creation events.
- Search for `@MockBean` in `@SpringBootTest` classes — each unique set invalidates the shared context.

**Root Cause**
`@MockBean` changes the `MergedContextConfiguration` key. A test with `@MockBean A` and one with `@MockBean B` each need a separate context.

**Fix**

```java
// BAD: @MockBean in @SpringBootTest forces its own context
@SpringBootTest
class CheckoutIntegrationTest {
    @MockBean PaymentGateway gatewayMock;  // ← breaks context sharing
}

// GOOD: if the external dependency can be stubbed without mockbean,
// use WireMock or a @TestConfiguration fake instead
@SpringBootTest
@AutoConfigureWireMock(port = 0)
class CheckoutIntegrationTest {
    // PaymentGateway is a real bean — calls go to WireMock
    // No @MockBean → context is shared with other @SpringBootTest classes
}

// ALSO GOOD: create ONE shared @MockBean base class so all subclasses
// share one context key rather than N separate keys
@SpringBootTest
abstract class MockBeanBase {
    @MockBean PaymentGateway gateway;
    @MockBean NotificationService notificationService;
}

class CheckoutIntegrationTest extends MockBeanBase { ... }
class RefundIntegrationTest   extends MockBeanBase { ... }
// Both share one Spring context
```

---

## Issue Type 5: Transaction Management Confusion — Tests Modify Production Data

**Symptoms**
- Integration test inserts a record and the record appears in production (staging environment).
- `@Transactional` on test rolls back before assertions can catch it.
- Service method has its own transaction; test `@Transactional` does not wrap it.

**How to Identify**
- If the test is annotated `@Transactional` but the service under test also uses `@Transactional(propagation=REQUIRES_NEW)`, the inner transaction commits independently.
- Enable `logging.level.org.springframework.transaction=DEBUG` to trace propagation.

**Root Cause**
`REQUIRES_NEW` suspends the test's outer transaction and commits in its own separate transaction. Test rollback only undoes non-committed outer changes.

**Fix**

```java
// Problem: inner transaction commits despite test @Transactional
@Service
class PaymentService {
    @Transactional(propagation = REQUIRES_NEW)  // commits regardless of outer transaction
    public void recordPayment(Payment p) { repo.save(p); }
}

// Test solution: do NOT use @Transactional on the test;
// instead use @Sql cleanup or TRUNCATE in @AfterEach
@SpringBootTest
class PaymentServiceIntegrationTest {

    @Autowired PaymentService paymentService;
    @Autowired PaymentRepository paymentRepository;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("DELETE FROM payments");
    }

    @Test
    void record_payment_persists_with_correct_status() {
        paymentService.recordPayment(new Payment(...));
        assertThat(paymentRepository.count()).isEqualTo(1);
    }
}
```

---

## Interview Checkpoints

1. Why does `@DataJpaTest` use H2 by default, and when is that a problem?
2. How do you prevent test data leaking between integration tests?
3. What happens when `@Transactional` is on both the test and the service method?
