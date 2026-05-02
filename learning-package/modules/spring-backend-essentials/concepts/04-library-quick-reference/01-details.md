# Library Quick Reference - Details

Use this as a fast lookup while building Spring backend services.

This is intentionally a compact subset.
For the comprehensive must-know catalog, see:
`../03-third-party-libraries-for-spring-backend/01-details.md`

## 1) Jackson
Dependency:
```xml
<dependency>
  <groupId>com.fasterxml.jackson.core</groupId>
  <artifactId>jackson-databind</artifactId>
</dependency>
```
Top methods:
- `readValue(...)`
- `writeValueAsString(...)`
- `convertValue(...)`
- `readerForUpdating(...)`
- `registerModule(new JavaTimeModule())`
Minimal example:
```java
ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
UserDto dto = mapper.readValue(json, UserDto.class);
String out = mapper.writeValueAsString(dto);
```
Top mistakes:
1. Money as `double` instead of `BigDecimal`
2. Missing timezone handling for date-time
3. Breaking DTO field names without alias/migration

## 2) Hibernate Validator
Dependency:
```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```
Top annotations:
- `@NotNull`, `@NotBlank`, `@Size`, `@Pattern`, `@Email`
- `@Positive`, `@PositiveOrZero`
- `@Valid` on controller params
Minimal example:
```java
public record CreateUserRequest(@NotBlank String name, @Email String email) {}

@PostMapping
public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest req) {
  ...
}
```
Top mistakes:
1. Validation annotations present but no `@Valid`
2. Inconsistent error payload for validation failures
3. Over-validating internal DTOs unnecessarily

## 3) MapStruct
Dependency:
```xml
<dependency>
  <groupId>org.mapstruct</groupId>
  <artifactId>mapstruct</artifactId>
  <version>1.5.5.Final</version>
</dependency>
```
Top APIs:
- `@Mapper(componentModel = "spring")`
- `@Mapping(...)`
- `@BeanMapping(ignoreByDefault = true)`
Minimal example:
```java
@Mapper(componentModel = "spring")
public interface UserMapper {
  UserResponse toResponse(UserEntity entity);
}
```
Top mistakes:
1. Missing annotation processor config
2. Silent field mismatch assumptions
3. Mapping entities directly to public contract without shaping

## 4) Resilience4j
Dependency:
```xml
<dependency>
  <groupId>io.github.resilience4j</groupId>
  <artifactId>resilience4j-spring-boot3</artifactId>
  <version>2.2.0</version>
</dependency>
```
Top annotations:
- `@CircuitBreaker`
- `@Retry`
- `@TimeLimiter`
- `@Bulkhead`
Minimal example:
```java
@CircuitBreaker(name = "payment", fallbackMethod = "fallback")
public PaymentResult pay(PaymentRequest req) {
  return client.pay(req);
}
```
Top mistakes:
1. Retrying non-idempotent operations
2. No jitter causing retry storms
3. No metrics/alerts for breaker state

## 5) OpenFeign
Dependency:
```xml
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```
Top APIs:
- `@EnableFeignClients`
- `@FeignClient(name = "users", url = "...")`
- Spring MVC method mappings inside interface
Minimal example:
```java
@FeignClient(name = "users", url = "${users.base-url}")
interface UserClient {
  @GetMapping("/users/{id}")
  UserDto get(@PathVariable Long id);
}
```
Top mistakes:
1. Missing timeouts
2. No fallback for dependency failure
3. Tight coupling to unstable external schemas

## 6) springdoc-openapi
Dependency:
```xml
<dependency>
  <groupId>org.springdoc</groupId>
  <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
  <version>2.5.0</version>
</dependency>
```
Top annotations:
- `@Operation`
- `@ApiResponse`
- `@Schema`
Minimal example:
```java
@Operation(summary = "Create payment")
@PostMapping("/payments")
public PaymentResponse create(@RequestBody CreatePaymentRequest req) { ... }
```
Top mistakes:
1. Docs drift from behavior
2. No examples in schema
3. Undocumented error responses

## 7) Flyway
Dependency:
```xml
<dependency>
  <groupId>org.flywaydb</groupId>
  <artifactId>flyway-core</artifactId>
</dependency>
```
Top usage:
- SQL files like `V1__init.sql`, `V2__add_index.sql`
- Auto-migration on startup
Minimal example:
```properties
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
```
Top mistakes:
1. Editing old migration files after deploy
2. Non-repeatable hotfix SQL outside migration flow
3. Backward-incompatible migration order

## 8) Micrometer
Dependency:
```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```
Top APIs:
- `Counter`
- `Timer`
- `Gauge`
- `MeterRegistry`
Minimal example:
```java
Counter c = Counter.builder("orders.created").register(registry);
c.increment();
```
Top mistakes:
1. High-cardinality tags (userId, requestId)
2. Missing latency percentiles
3. Metrics without alert thresholds

## 9) OpenTelemetry
Dependency (conceptual; depends on stack):
- OTel SDK + exporter + instrumentation
Top APIs:
- `Tracer.spanBuilder(...)`
- span attributes/events
Minimal example:
```java
Span span = tracer.spanBuilder("payment.call").startSpan();
try (Scope scope = span.makeCurrent()) {
  ...
} finally {
  span.end();
}
```
Top mistakes:
1. Not propagating context across async boundaries
2. Creating too many noisy spans
3. No correlation with logs and metrics

## 10) Testcontainers
Dependency:
```xml
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>postgresql</artifactId>
  <scope>test</scope>
</dependency>
```
Top APIs:
- `@Testcontainers`
- `@Container`
- `PostgreSQLContainer`
Minimal example:
```java
@Container
static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");
```
Top mistakes:
1. Overusing for trivial unit tests
2. Slow test suite due to poor test slicing
3. No data reset strategy between tests

## 11) WireMock
Dependency:
```xml
<dependency>
  <groupId>org.wiremock</groupId>
  <artifactId>wiremock-standalone</artifactId>
  <version>3.5.2</version>
  <scope>test</scope>
</dependency>
```
Top APIs:
- `stubFor(...)`
- `verify(...)`
- request matchers (`urlEqualTo`, `withHeader`)
Minimal example:
```java
stubFor(get(urlEqualTo("/users/1"))
  .willReturn(aResponse().withStatus(200).withBody("{\"id\":1}")));
```
Top mistakes:
1. Overly strict stubs causing brittle tests
2. Not testing error/timeout paths
3. Stub behavior diverging from real provider
