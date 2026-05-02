# Solution 04: Resilience and External Dependencies

## Problem Restatement
Handle dependency slowness and outages without causing retry storms or full service collapse, while improving integration test confidence.

## Assumptions
1. External dependencies are HTTP-based.
2. Resilience4j is available.
3. Some workflows can return degraded responses.

## Use Cases
1. Downstream catalog or payment service becoming slow during traffic spikes.
2. Partial outage where non-critical dependency should degrade, not break checkout.
3. Production-only failures not visible in fully mocked local test flows.

## Solution Design
1. Retry and timeout budget:
- End-to-end timeout budget: 1200 ms.
- Dependency call timeout: 350 ms.
- Retry max attempts: 2 with jittered backoff.

2. Circuit breaker and fallback:
- Open circuit at 50% failure or 60% slow-call threshold.
- Fallback returns degraded but safe response.

3. Isolation:
- Separate thread pool/bulkhead for external calls.
- Protect core checkout path from non-critical dependency failures.

4. Confidence tests:
- Contract tests against real sandbox dependency.
- Failure injection for timeout and 5xx behavior.

## Coding Example
```java
@Configuration
class ResilienceConfig {
    @Bean
    Customizer<Resilience4JCircuitBreakerFactory> customizer() {
        return factory -> factory.configure(builder -> builder
                .circuitBreakerConfig(CircuitBreakerConfig.custom()
                        .failureRateThreshold(50)
                        .slowCallRateThreshold(60)
                        .slowCallDurationThreshold(Duration.ofMillis(300))
                        .waitDurationInOpenState(Duration.ofSeconds(10))
                        .build())
                .timeLimiterConfig(TimeLimiterConfig.custom()
                        .timeoutDuration(Duration.ofMillis(350))
                        .build()), "catalog");
    }
}

@Service
class CatalogClient {
    @CircuitBreaker(name = "catalog", fallbackMethod = "fallback")
    @Retry(name = "catalog")
    Mono<CatalogItem> getBySku(String sku) {
        return webClient.get().uri("/items/{sku}", sku).retrieve().bodyToMono(CatalogItem.class);
    }

    Mono<CatalogItem> fallback(String sku, Throwable ex) {
        return Mono.just(new CatalogItem(sku, "Temporarily unavailable", true));
    }
}
```

## Test Strategy
1. Failure injection tests:
- Simulate 800 ms latency and verify timeout path.
- Simulate sustained 5xx and verify circuit opens.

2. Integration confidence tests:
- Run daily against real sandbox dependencies.

3. CI balance:
- Keep one minimal real-integration suite; rest remain mocked/unit.

## Observability
1. Metrics:
- `dependency.latency.p95`
- `circuitbreaker.open.count`
- `retry.attempt.count`

2. Logs:
- `requestId`, `dependency`, `outcome`, `fallbackUsed`.

3. Alerts:
- Breaker open > 5 minutes.
- Retry volume surge > 2x baseline.

## Rollout and Rollback
1. Rollout:
- Start conservative retry budget in canary.
- Compare end-user latency and error ratio before full release.

2. Rollback trigger:
- p95 latency and 5xx both exceed SLO for 10 minutes.

3. Rollback action:
- Reduce retry aggressiveness and tighten timeout immediately.
