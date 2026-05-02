# Integration Testing — Interview Questions

## L1 — Fundamentals (Junior)

**Q1. What is the difference between `@DataJpaTest` and `@SpringBootTest` for database tests?**

`@DataJpaTest` loads only the JPA slice: repositories, entities, `DataSource`, `JdbcTemplate`, and Flyway/Liquibase. It does NOT load controllers, services, or `@Component` beans. This makes it fast and focused for testing repository queries. `@SpringBootTest` loads the full context (all beans). Use `@DataJpaTest` when verifying a custom JPQL or native query; use `@SpringBootTest` when testing the full flow from controller to DB.

---

**Q2. What does `@DynamicPropertySource` do in a Testcontainers test?**

`@DynamicPropertySource` is a Spring test hook that runs after the container starts but before the `ApplicationContext` is created. It lets you inject runtime values (container port, JDBC URL, username/password) into Spring's `Environment` so the application picks up the real container coordinates rather than the configured static values.

```java
@DynamicPropertySource
static void props(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
}
```

---

**Q3. Why do `@DataJpaTest` tests auto-rollback after each test method?**

`@DataJpaTest` is meta-annotated with `@Transactional`, so each test runs inside a transaction that is rolled back on completion. This means the database state is reset after every test without requiring explicit cleanup SQL. Note: this only works if the repository under test participates in the same transaction — it breaks when using `REQUIRES_NEW` propagation.

---

**Q4. What is Testcontainers and why do you need it?**

Testcontainers is a Java library that starts real Docker containers (PostgreSQL, Kafka, Redis, etc.) as part of the test lifecycle. You need it because in-memory alternatives (H2, embedded Kafka) do not support all production database features (PostgreSQL-specific types, JSON operators, native queries). Testcontainers tests give you high confidence that the real infrastructure is exercised correctly.

---

**Q5. How does `@Testcontainers` and `@Container` work together in JUnit 5?**

`@Testcontainers` activates JUnit 5 extension that manages container lifecycle. `@Container` on a `static` field means the container starts before any test method and stops after all tests in the class complete. `@Container` on an instance field starts/stops the container per test method. `static` is almost always preferred for performance.

---

## L2 — Intermediate

**Q6. How do you prevent a new Docker container from spinning up for every test class?**

Use a shared base class with a `static` container field:

```java
abstract class IntegrationBase {
    static final PostgreSQLContainer<?> PG =
        new PostgreSQLContainer<>("postgres:16-alpine").withReuse(true);
    static { PG.start(); }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
    }
}
```

The `static {}` block runs once per JVM. `.withReuse(true)` (requires `testcontainers.reuse.enable=true` in `~/.testcontainers.properties`) prevents Testcontainers from stopping the container between test suite runs in development.

---

**Q7. You have a custom native SQL query that uses PostgreSQL-specific syntax. How do you make sure it's tested correctly?**

Use `@DataJpaTest` with `@AutoConfigureTestDatabase(replace = Replace.NONE)` to prevent H2 substitution, and provide a real PostgreSQL Testcontainer via `@DynamicPropertySource`. H2 does not support PostgreSQL-specific syntax (`::jsonb`, `ILIKE`, `array_agg`), so the test with H2 would pass but the query would fail in production. The Testcontainer ensures the actual PostgreSQL engine executes the query.

---

**Q8. How do you write an integration test for a Kafka event published by a service?**

Use `@EmbeddedKafka` to start an in-process Kafka broker. Create a test `KafkaConsumer` that subscribes to the topic. Call the service method, then use `KafkaTestUtils.getRecords(consumer, timeout)` to poll for messages with a timeout. Assert the payload content after deserialization.

```java
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"order-events"})
class OrderEventPublishingTest {
    @Autowired OrderService svc;
    Consumer<String, String> testConsumer; // configured in @BeforeEach

    @Test
    void placing_order_publishes_event() {
        svc.createOrder(validCommand());
        var records = KafkaTestUtils.getRecords(testConsumer, Duration.ofSeconds(5));
        assertThat(records).hasSize(1);
    }
}
```

---

**Q9. What happens when `@Transactional` is on both the test class and the service method with `REQUIRES_NEW`?**

The test-level `@Transactional` wraps the test method in an outer transaction. When the service method has `REQUIRES_NEW`, Spring suspends the outer transaction and starts an independent inner transaction. That inner transaction commits to the database. When the test finishes and's its outer transaction rolls back, only the operations done in the outer transaction are undone — the inner committed data remains. Tests that rely on rollback for isolation will see data leaking from tests using `REQUIRES_NEW` services. Fix: use `@Sql` based cleanup in `@AfterEach` instead of relying on test rollback.

---

## L3 — Senior

**Q10. How do you design integration tests so they don't slow down the fast feedback loop for developers?**

Separate integration tests from unit tests at the build level:
1. Tag integration tests with `@Tag("integration")` or put them in `src/integration-test/`.
2. Configure Surefire to run only unit tests in the default phase; Failsafe runs integration tests in `integration-test` phase.
3. In the developer's IDE, the `mvn test` command runs in 30 seconds. Integration tests run only in the `mvn verify` or CI pipeline.
4. Use the shared container base class to ensure integration tests themselves run fast (< 2 minutes total).

```xml
<!-- pom.xml: run integration tests with Failsafe only -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-failsafe-plugin</artifactId>
    <configuration>
        <groups>integration</groups>
    </configuration>
</plugin>
```

---

**Q11. How would you integration-test a Flyway migration to ensure a new column is added correctly?**

```java
@SpringBootTest
@Testcontainers
class FlywayMigrationTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired DataSource ds;

    @Test
    void V3_migration_adds_currency_column_to_orders() throws Exception {
        try (var con = ds.getConnection()) {
            var cols = con.getMetaData().getColumns(null, null, "orders", "currency");
            assertThat(cols.next()).isTrue();
            assertThat(cols.getString("TYPE_NAME")).isEqualTo("varchar");
        }
    }
}
```

This catches schema migration regressions before deployment.

---

**Q12. How do you avoid `@MockBean` breaking Spring context caching in a large integration test suite?**

1. **WireMock as a drop-in**: replace `@MockBean ExternalHttpClient` with WireMock — the bean stays real, calls go to a stub server.
2. **`@TestConfiguration` fakes**: write a `FakePaymentGateway` in `test/` that implements the interface with in-memory logic. Include it via `@Import(TestConfig.class)` rather than `@MockBean`.
3. **Consolidate**: when `@MockBean` is unavoidable, put all mocks into one base class so all subclasses share one context key ($n$ subclasses → 1 context instead of $n$).

---

## L4 — Staff / Lead

**Q13. When would you choose Testcontainers over an in-process fake (H2, EmbeddedKafka) for an integration test tier?**

Use Testcontainers when:
- The production database uses features not supported by the in-process alternative (PostgreSQL JSON operators, array types, full-text search).
- The test is validating Flyway migration DDL that is database-dialect-specific.
- Kafka consumer group rebalancing or partition assignment behavior is important.
- Redis eviction policy or Lua scripts are part of the feature.

Use in-process fakes (H2, EmbeddedKafka) when:
- The test is validating JPQL that is portable across dialects.
- Startup time matters more than fidelity (developer fast-feedback tests).
- Container Docker daemon availability is not guaranteed in all environments.

The decision is a trade-off between fidelity and speed. A platform standard might be: H2 for fast repository tests (`@DataJpaTest`), Testcontainers for integration tests that run in the `verify` phase.

---

**Q14. How would you set up a testing infrastructure strategy for a team owning 8 microservices, each with integration tests using PostgreSQL and Kafka?**

1. **Shared test library**: publish a `platform-testcontainers-support` JAR containing pre-configured base classes (`PostgresIntegrationBase`, `KafkaIntegrationBase`) with pinned image versions, `@DynamicPropertySource` wired correctly, and shared `@BeforeEach` cleanup utilities.
2. **Container reuse**: enable `testcontainers.reuse.enable=true` in CI agent Docker daemon config; all 8 services share one long-lived container per type rather than 8×2 = 16 containers.
3. **CI pipeline design**: unit tests → API slice tests → integration tests as separate stages. Integration tests run in a Failsafe phase on a dedicated CI node with Docker available.
4. **Image pinning policy**: pin container versions in the shared library; manage upgrades centrally so teams don't diverge.
5. **Observability**: emit test-timing metrics to a dashboard; flag tests taking > 30 seconds for investigation.
