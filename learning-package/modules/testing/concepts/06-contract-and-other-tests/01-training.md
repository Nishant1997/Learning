# Contract, Performance, and Advanced Test Types — Training

## What Is This

Beyond unit, mock, API, and integration tests, a production-grade test strategy includes:

| Test Type | What It Verifies | Primary Tool |
|---|---|---|
| **Consumer-Driven Contract** | Two services agree on API shape | Pact |
| **Mutation Testing** | Your tests actually catch bugs | Pitest |
| **Performance / Micro-benchmark** | Throughput and latency of critical paths | JMH |
| **Security Testing** | Auth bypass, injection, unsafe defaults | OWASP ZAP, manual review |
| **Smoke / Sanity Tests** | Deployed service is alive and wired | Spring Actuator + `@SpringBootTest` |
| **End-to-End (E2E) Tests** | Full user journey through the system | Cucumber + Selenium / API scripts |

---

## Consumer-Driven Contract Testing with Pact

### Why It Exists

Microservices communicate over HTTP or messaging. If Service A (consumer) expects `{ "id": "...", "status": "CONFIRMED" }` from Service B (provider), and Service B renames `status` to `orderStatus`, A breaks silently at runtime. Pact catches this before deployment.

### Flow

```
Consumer writes pact test → generates pact file → uploads to Pact Broker
Provider runs pact verification test → downloads pact → verifies → notifies Broker
Deployment blocked if verification fails
```

### Consumer Side (writes the contract)

```java
// In Service A (consumer), pact test generates a contract file
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "order-service", port = "8080")
class OrderClientPactTest {

    @Pact(consumer = "checkout-service")
    public RequestResponsePact getOrderByIdPact(PactDslWithProvider builder) {
        return builder
            .given("order 123 exists")
            .uponReceiving("a request for order 123")
                .path("/orders/123")
                .method("GET")
            .willRespondWith()
                .status(200)
                .body(LambdaDsl.newJsonBody(body -> body
                    .stringType("id")
                    .stringMatcher("status", "CONFIRMED|PENDING|CANCELLED")
                    .numberType("total")
                ).build())
            .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getOrderByIdPact")
    void consumer_can_retrieve_order(MockServer mockServer) {
        OrderClient client = new OrderClient("http://localhost:" + mockServer.getPort());
        OrderDto order = client.getById("123");

        assertThat(order.status()).isNotNull();
        assertThat(order.total()).isPositive();
    }
}
```

### Provider Side (verifies the contract)

```java
@Provider("order-service")
@PactBroker(url = "${PACT_BROKER_URL}")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class OrderServicePactVerificationTest {

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyPact(PactVerificationContext ctx) {
        ctx.verifyInteraction();
    }

    @State("order 123 exists")
    void setupOrder123() {
        orderRepository.save(new Order("123", CONFIRMED, Money.of(99.99)));
    }
}
```

---

## Mutation Testing with Pitest

Mutation testing deliberately introduces small code faults (mutants) and checks if your test suite catches them. A high coverage % does not mean your tests are sensitive — Pitest proves it.

### Maven Configuration

```xml
<plugin>
    <groupId>org.pitest</groupId>
    <artifactId>pitest-maven</artifactId>
    <version>1.15.0</version>
    <configuration>
        <targetClasses>
            <param>com.example.orders.*</param>
        </targetClasses>
        <targetTests>
            <param>com.example.orders.*Test</param>
        </targetTests>
        <mutationThreshold>80</mutationThreshold>  <!-- fail if < 80% mutants killed -->
    </configuration>
    <dependencies>
        <dependency>
            <groupId>org.pitest</groupId>
            <artifactId>pitest-junit5-plugin</artifactId>
            <version>1.2.1</version>
        </dependency>
    </dependencies>
</plugin>
```

Run: `mvn test-compile org.pitest:pitest-maven:mutationCoverage`

Surviving mutants (mutants your tests did NOT kill) reveal production logic that is tested but not asserted.

---

## Performance Micro-benchmarks with JMH

JMH (Java Microbenchmark Harness) is the only correct way to benchmark Java code. Never use `System.currentTimeMillis()` in a loop — the JIT must warm up.

### Setup

```xml
<dependency>
    <groupId>org.openjdk.jmh</groupId>
    <artifactId>jmh-core</artifactId>
    <version>1.37</version>
    <scope>test</scope>
</dependency>
```

### Benchmark Class

```java
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 3, time = 1, timeUnit = SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = SECONDS)
@Fork(1)
public class PricingEngineBenchmark {

    private PricingEngine engine;
    private PriceRequest request;

    @Setup
    public void setup() {
        engine = new PricingEngine();
        request = buildTypicalRequest();
    }

    @Benchmark
    public Money calculatePrice() {
        return engine.calculate(request);
    }
}
```

Run via: `java -jar target/benchmarks.jar` (requires configuring the JMH main class in the JAR manifest).

---

## Smoke Tests — Verifying a Deployed Service

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
class SmokeTest {

    @Autowired TestRestTemplate restTemplate;

    @Test
    void health_endpoint_is_up() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);
        assertThat(response.getStatusCode()).isEqualTo(OK);
        assertThat(response.getBody()).contains("\"status\":\"UP\"");
    }

    @Test
    void info_endpoint_exposes_build_version() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/info", String.class);
        assertThat(response.getStatusCode()).isEqualTo(OK);
        assertThat(response.getBody()).contains("\"version\"");
    }
}
```

---

## How Many E2E Tests?

The pyramid rule: **keep E2E tests sparse**. Each E2E test:
- Takes 10–60 seconds to run.
- Is brittle (UI changes, environment flakiness).
- Covers the full critical path — not every edge case.

Guideline:
- 1 E2E per major user journey (not per endpoint).
- Edge cases belong in unit or API tests.
- A service with 50 unit tests + 10 API tests + 5 integration tests + 2 E2E tests is typically well-balanced.

---

## Interview Checkpoints

1. What problem does Pact solve that integration tests cannot?
2. What does a "surviving mutant" mean in Pitest results?
3. Why must performance benchmarks use JMH rather than a manual loop?
