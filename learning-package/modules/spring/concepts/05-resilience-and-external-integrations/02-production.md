# Resilience and External Integrations - Production

## Common Production Failures
1. Cascading timeouts across dependency chains.
2. Retry amplification that overloads already-degraded services.
3. Lack of fallback paths for partial dependency failures.

## Production Practices
1. Budget end-to-end timeout and allocate per dependency hop.
2. Use bounded retry with jitter and explicit exception allow-list.
3. Open circuit quickly on sustained failure rate or slow-call spikes.
4. Isolate integration thread pools and queue boundaries.

## Coding Examples

```java
@Configuration
class ClientResilienceConfig {
	@Bean
	Customizer<Resilience4JCircuitBreakerFactory> breakerConfig() {
		return factory -> factory.configure(builder -> builder
				.circuitBreakerConfig(CircuitBreakerConfig.custom()
						.failureRateThreshold(50)
						.slowCallDurationThreshold(Duration.ofMillis(700))
						.slowCallRateThreshold(60)
						.waitDurationInOpenState(Duration.ofSeconds(10))
						.build())
				.timeLimiterConfig(TimeLimiterConfig.custom()
						.timeoutDuration(Duration.ofSeconds(1))
						.build()), "catalogClient");
	}
}
```

```java
@Service
class CatalogService {
	private final WebClient webClient;

	CatalogService(WebClient webClient) {
		this.webClient = webClient;
	}

	@CircuitBreaker(name = "catalogClient", fallbackMethod = "fallback")
	@Retry(name = "catalogClient")
	public Mono<CatalogItem> fetch(String sku) {
		return webClient.get().uri("/items/{sku}", sku)
				.retrieve()
				.bodyToMono(CatalogItem.class);
	}

	Mono<CatalogItem> fallback(String sku, Throwable ex) {
		return Mono.just(new CatalogItem(sku, "Unavailable", true));
	}
}
```

Confidence Boost: This is exactly the kind of timeout-retry-breaker setup used to stop cascading failures in distributed systems.

## Operational Checklist
1. Breaker thresholds are validated with load tests.
2. Fallback behavior is tested and monitored.
3. Alerting includes dependency latency, breaker-open time, and retry volume.

## Try It Yourself (15-20 min)
1. Set timeout, retry, and breaker thresholds for one dependency and justify each value.
2. Add a fallback response that is safe for user experience and clearly marked as degraded.
3. Simulate dependency slowness and confirm breaker-open behavior through metrics/logs.
