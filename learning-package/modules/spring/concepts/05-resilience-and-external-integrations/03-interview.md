# Resilience and External Integrations - Interview

## Questions You Should Answer Clearly
1. How do you choose timeout and retry settings for one dependency?
2. What makes a retry safe or unsafe?
3. How do you tune a circuit breaker and validate it?
4. What metrics prove your resilience design is working?

## Strong Answer Signals
1. Uses concrete thresholds and rollout safeguards.
2. Explains failure-mode-driven design, not library-first design.
3. Includes operability and incident response thinking.

## Coding Examples You Can Explain

```java
@Bean
Retry paymentRetry() {
	return Retry.of("payment", RetryConfig.custom()
			.maxAttempts(3)
			.waitDuration(Duration.ofMillis(150))
			.retryExceptions(IOException.class, TimeoutException.class)
			.ignoreExceptions(BusinessValidationException.class)
			.build());
}
```

```java
public CompletionStage<Receipt> chargeWithPolicy(Supplier<CompletionStage<Receipt>> action) {
	CircuitBreaker breaker = CircuitBreaker.ofDefaults("payment");
	Supplier<CompletionStage<Receipt>> guarded = CircuitBreaker
			.decorateCompletionStage(breaker, Executors.newSingleThreadScheduledExecutor(), action);
	return guarded.get();
}
```

Confidence Boost: If you can justify which exceptions are retryable and why, your resilience answers become credible and production-oriented.

## Try It Yourself (10-15 min)
1. Explain why some failures should never be retried with one business example.
2. Propose breaker thresholds for a dependency with p95 latency of 450 ms.
3. List three metrics you would watch after deploying resilience policy changes.
