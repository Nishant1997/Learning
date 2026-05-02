# Integration Testing — Training

## What Is This

Integration tests verify that multiple real components work correctly together: controller + service + repository + database, or service + message broker, or service + external HTTP client. They load a real (or near-real) Spring context and use real infrastructure via containers or embedded runtimes.

The two most important tools are:
- **Testcontainers** — spins up real Docker containers (PostgreSQL, Kafka, Redis) for tests
- **Spring Data JPA test slices** (`@DataJpaTest`) — loads repository layer with a real DB (H2 or Testcontainers)

---

## When to Use Integration Tests

| Situation | Recommended Test Type |
|---|---|
| Repository query correctness (custom JPQL, native) | `@DataJpaTest` |
| Full controller → service → DB wiring | `@SpringBootTest` + Testcontainers |
| Kafka producer/consumer flow | `@SpringBootTest` + embedded Kafka or Testcontainers |
| Database migration compatibility | `@SpringBootTest` + Testcontainers with flyway |
| Cross-service HTTP wiring | `@SpringBootTest` + WireMock |
| Cache eviction behavior | `@SpringBootTest` + Redis Testcontainer |

---

## Core API at a Glance

| Class / Annotation | Purpose |
|---|---|
| `@DataJpaTest` | Loads only JPA slice: repos, entities, `DataSource`, Flyway |
| `@AutoConfigureTestDatabase(replace = NONE)` | Don't replace datasource — use real DB (Testcontainers) |
| `@Testcontainers` | Enable Testcontainer lifecycle management in JUnit 5 |
| `@Container` | Declare a container field managed by JUnit |
| `@DynamicPropertySource` | Inject container port/host into Spring properties at runtime |
| `@SpringBootTest` | Full application context |
| `@EmbeddedKafka` | In-process Kafka broker for messaging tests |
| `@Transactional` (on test) | Roll back DB changes after each test |
| `@Sql(scripts = "...")` | Run SQL before/after test for setup/cleanup |
| `TestEntityManager` | JPA entity manager for test state setup in `@DataJpaTest` |

---

## Code Examples

### A. `@DataJpaTest` with Testcontainers (real PostgreSQL)

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class OrderRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test_db");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired OrderRepository orderRepository;
    @Autowired TestEntityManager em;

    @Test
    void findByCustomerId_returns_only_that_customers_orders() {
        Customer c1 = em.persist(new Customer("alice"));
        Customer c2 = em.persist(new Customer("bob"));
        em.persist(new Order(c1, CONFIRMED));
        em.persist(new Order(c1, PENDING));
        em.persist(new Order(c2, CONFIRMED));
        em.flush();

        List<Order> result = orderRepository.findByCustomerId(c1.getId());

        assertThat(result).hasSize(2)
            .allMatch(o -> o.getCustomerId().equals(c1.getId()));
    }
}
```

### B. Reusing a single container across the entire test suite

```java
// Shared base class — container started once, reused by all subclasses
abstract class PostgresIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES;

    static {
        POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withReuse(true);  // requires ~/.testcontainers.properties: testcontainers.reuse.enable=true
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }
}

@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
class OrderRepositoryTest extends PostgresIntegrationTest { ... }

@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
class CustomerRepositoryTest extends PostgresIntegrationTest { ... }
```

The `static` block runs once per JVM. With `.withReuse(true)`, the container is not stopped between test classes.

### C. Full `@SpringBootTest` integration test with Testcontainers

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Testcontainers
class OrderFlowIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void setProps(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired TestRestTemplate restTemplate;
    @Autowired OrderRepository orderRepository;

    @Test
    @Sql(scripts = "/sql/clear-orders.sql", executionPhase = AFTER_TEST_METHOD)
    void place_order_persists_to_db_and_returns_201() {
        ResponseEntity<String> response = restTemplate.postForEntity(
            "/orders", validOrderRequest(), String.class);

        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        assertThat(orderRepository.count()).isEqualTo(1);
    }
}
```

### D. Kafka integration test with `@EmbeddedKafka`

```java
@SpringBootTest
@EmbeddedKafka(
    partitions = 1,
    topics = {"order-events"},
    brokerProperties = {"listeners=PLAINTEXT://localhost:${kafka.port:0}", "port=0"}
)
class OrderEventPublishingTest {

    @Autowired OrderService orderService;

    @Autowired
    @Qualifier("testConsumer")
    Consumer<String, String> testConsumer;

    @BeforeEach
    void subscribeConsumer() {
        testConsumer.subscribe(List.of("order-events"));
    }

    @Test
    void placing_order_publishes_order_created_event() {
        orderService.createOrder(validCommand());

        ConsumerRecords<String, String> records =
            KafkaTestUtils.getRecords(testConsumer, Duration.ofSeconds(5));

        assertThat(records).hasSize(1);
        OrderCreatedEvent event = deserialize(records.iterator().next().value());
        assertThat(event.status()).isEqualTo(CONFIRMED);
    }
}
```

### E. Database migration test — verify schema is correct after Flyway

```java
@SpringBootTest
@Testcontainers
class FlywayMigrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
        r.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired DataSource dataSource;

    @Test
    void orders_table_has_expected_columns() throws Exception {
        try (Connection con = dataSource.getConnection()) {
            ResultSet cols = con.getMetaData()
                .getColumns(null, null, "orders", null);
            Set<String> columnNames = new HashSet<>();
            while (cols.next()) columnNames.add(cols.getString("COLUMN_NAME"));

            assertThat(columnNames).contains("id", "customer_id", "status", "created_at");
        }
    }
}
```

---

## Integration Test Quality Rules

1. **Prefer a shared container** via a base class — never spin up a new container per test class.
2. **Use `@Transactional` on the test class** for `@DataJpaTest` to auto-rollback after each test.
3. **Use `@Sql` cleanup scripts** for `@SpringBootTest` tests (transactions don't auto-roll back).
4. **Keep container images pinned** (`postgres:16-alpine`, not `postgres:latest`) so tests are reproducible.
5. **Put integration tests in a separate Maven module or Surefire group** (`@Tag("integration")`) so unit tests CI can run fast.

---

## Interview Checkpoints

1. What is the difference between `@DataJpaTest` and `@SpringBootTest` for database tests?
2. How does `@DynamicPropertySource` connect a Testcontainer to the Spring context?
3. Why is a shared static container better than a per-class container?
