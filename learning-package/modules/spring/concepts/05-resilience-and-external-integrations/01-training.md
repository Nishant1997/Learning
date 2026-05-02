# Resilience and External Integrations - Training

## Objective
Learn how to call external systems safely in Spring so dependency issues do not become full outages.

## 1) Concepts You Must Understand

1. Timeout is mandatory; no timeout means unbounded waiting.
2. Retry must be bounded and only for safe/recoverable failures.
3. Circuit breaker protects your service from repeated failing calls.
4. Fallback should preserve user experience without hiding hard failures.
5. Idempotency and retry are linked: non-idempotent calls need extra protection.

## 2) Code: How To Use It

### A. Resilience annotations on integration call
```java
@Service
public class PaymentGatewayService {

		@Retry(name = "paymentRetry")
		@CircuitBreaker(name = "paymentBreaker", fallbackMethod = "fallback")
		@TimeLimiter(name = "paymentTimeout")
		public CompletableFuture<String> charge(String orderId) {
				return CompletableFuture.supplyAsync(() -> "ok");
		}

		public CompletableFuture<String> fallback(String orderId, Throwable t) {
				return CompletableFuture.completedFuture("degraded");
		}
}
```

### B. Externalized policy configuration example
```yaml
resilience4j:
	retry:
		instances:
			paymentRetry:
				max-attempts: 3
				wait-duration: 200ms
	circuitbreaker:
		instances:
			paymentBreaker:
				failure-rate-threshold: 50
				sliding-window-size: 20
	timelimiter:
		instances:
			paymentTimeout:
				timeout-duration: 800ms
```

## 3) Widely Used Methods and Annotations

Resilience annotations:
1. `@Retry`
2. `@CircuitBreaker`
3. `@TimeLimiter`
4. `@Bulkhead`

Core policy ideas you should remember:
1. max attempts
2. wait duration and jitter
3. breaker failure threshold
4. timeout budget per dependency

## 4) Recall Drills

1. Explain retry storm in one minute.
2. Explain when retry is unsafe.
3. Write one fallback signature from memory.
4. Define one rollback trigger based on dependency metrics.

## 5) References

1. Resilience4j Docs: https://resilience4j.readme.io/docs
2. Spring Cloud Circuit Breaker: https://docs.spring.io/spring-cloud-circuitbreaker/reference/
3. Azure Retry Pattern (general guidance): https://learn.microsoft.com/azure/architecture/patterns/retry
