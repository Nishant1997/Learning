# Third-Party Libraries for Spring Backend - Details

## Learning Goal
Know the full backend library landscape a Spring and Java backend developer should recognize, and understand when each library is relevant.

## How To Read This Catalog
- Tier 1: Must know for most backend teams.
- Tier 2: Very common in production systems.
- Tier 3: Context-dependent but important in specific architectures.

## A) API and JSON Layer

### Tier 1
1. Jackson
- JSON binding, custom serializers/deserializers, DTO evolution.

2. Hibernate Validator (Jakarta Validation)
- Request/DTO validation and constraint-based error handling.

3. springdoc-openapi
- API contract documentation and discoverability.

### Tier 2
4. JsonPath
- Querying and asserting JSON structures in tests and transformations.

5. Everit/NetworkNT JSON Schema Validator
- Runtime payload validation against JSON schema.

## B) Mapping and Object Transformation

### Tier 1
6. MapStruct
- Compile-time DTO mapping for performance and safety.

### Tier 2
7. ModelMapper
- Reflection-based mapping for rapid prototyping (with caution).

## C) HTTP Clients and Integration

### Tier 1
8. OpenFeign
- Declarative internal/external service clients.

9. Spring WebClient (reactor-netty stack)
- Non-blocking HTTP clients and streaming integrations.

### Tier 2
10. OkHttp
- Efficient HTTP transport client in custom integrations.

11. Retrofit
- Typed HTTP clients outside Spring Cloud-heavy stacks.

## D) Resilience and Fault Tolerance

### Tier 1
12. Resilience4j
- Retry, circuit breaker, time limiter, bulkhead, rate limiter.

### Tier 2
13. Failsafe
- Lightweight resilience policies for standalone Java services.

## E) Persistence and Querying

### Tier 1
14. Flyway
- Versioned migration workflow.

15. Liquibase
- Change-log-driven schema evolution (common enterprise choice).

16. jOOQ
- Type-safe SQL DSL for query-heavy systems.

### Tier 2
17. QueryDSL
- Type-safe query construction with JPA and SQL modules.

18. MyBatis
- Explicit SQL mapping for SQL-first teams.

## F) Caching and Data Grids

### Tier 1
19. Caffeine
- In-memory high-performance caching.

20. Spring Data Redis client stack (Lettuce/Jedis)
- Distributed cache/session/rate-limit backing.

### Tier 2
21. Hazelcast
- Distributed in-memory data grid and compute patterns.

22. Ehcache
- Local/distributed caching in legacy and mixed stacks.

## G) Messaging and Streaming

### Tier 1
23. Spring for Apache Kafka
- Event streaming, consumer groups, retries, DLQ patterns.

24. Spring AMQP (RabbitMQ)
- Queue-based async processing patterns.

### Tier 2
25. Kafka Streams
- Stream processing and stateful event transformations.

26. Debezium
- CDC pipelines from database change logs.

## H) Observability

### Tier 1
27. Micrometer
- Metrics instrumentation standard in Spring Boot.

28. OpenTelemetry
- Tracing and context propagation.

29. Logback with structured logging encoder
- Queryable JSON logs and correlation fields.

### Tier 2
30. Prometheus client ecosystem
- Metrics scraping/aggregation conventions.

31. Grafana dashboards and alerting integrations
- Visualization and SLO-oriented operations.

## I) Security and Identity

### Tier 1
32. Spring Security OAuth2 Resource Server stack
- JWT/OAuth2 token validation and authorization.

33. Nimbus JOSE + JWT
- Advanced JWT handling, signing, and key rotation workflows.

34. Bouncy Castle
- Extended cryptographic primitives when JDK defaults are insufficient.

### Tier 2
35. OWASP Java Encoder
- Safe output encoding for user content and logs.

36. Bucket4j
- Token bucket rate limiting, often security-adjacent.

## J) Testing and Quality

### Tier 1
37. Testcontainers
- Real dependency integration tests (DB, Kafka, Redis).

38. WireMock
- Deterministic external API simulation.

39. Rest Assured
- HTTP API testing with readable assertions.

40. Awaitility
- Reliable async/wait assertions.

### Tier 2
41. Pact (consumer-driven contract testing)
- Provider-consumer compatibility in distributed teams.

42. ArchUnit
- Architecture rule tests for package/dependency boundaries.

## K) Search and Text Processing

### Tier 2
43. Elasticsearch Java client
- Full-text search and aggregations.

44. Apache Lucene
- Low-level search engine capabilities when direct control is needed.

## L) File/Object Storage and Data Formats

### Tier 2
45. AWS SDK v2 / Azure SDK / GCP SDK
- Cloud storage and service integrations.

46. Apache Commons CSV / OpenCSV
- CSV ingest/export pipelines.

47. Apache POI
- Excel document processing.

48. Apache Avro / Protobuf
- Schema-based binary formats for high-throughput services.

## M) Utilities and General Productivity

### Tier 1
49. Apache Commons Lang
- Core string/object/number/time helpers.

50. Guava
- Collections/cache/concurrency utilities.

51. Lombok
- Boilerplate reduction (used carefully with team conventions).

### Tier 2
52. Vavr
- Functional constructs for immutable/error-handling styles.

## N) Scheduling and Batch

### Tier 1
53. ShedLock
- Distributed lock coordination for scheduled tasks.

54. Quartz
- Advanced job scheduling workflows.

55. Spring Batch ecosystem libraries
- Reliable large-scale batch processing.

## Recommended Baseline by Experience

### Beginner baseline (learn first)
- Jackson
- Validator
- MapStruct
- OpenFeign/WebClient
- Resilience4j
- Flyway or Liquibase
- Micrometer
- OpenTelemetry
- Testcontainers
- WireMock

### Mid-level expansion
- Kafka stack
- Caffeine + Redis stack
- Pact
- jOOQ or QueryDSL
- Security-focused JWT tooling

### Senior/architect expansion
- CDC/event streaming ecosystem
- Search stack
- Multi-cloud SDK integration
- Architecture testing and governance tooling

## Final Rule
You do not need all libraries in one service. You must know:
1. Which category solves which class of problem.
2. Which library is the default choice in your team context.
3. Failure modes and operational cost of each choice.
