# Resilience and External Integrations — Training

## What Is This

Resilience patterns protect your service from failures in downstream dependencies — external APIs, databases, message brokers. Resilience4j is the primary library in the Spring ecosystem, providing circuit breakers, rate limiters, bulkheads, retries, and time limiters as composable decorators. `WebClient` is the preferred non-blocking HTTP client for calling external services.

---

## Where and Why to Use

| Situation | Pattern |
|---|---|
| External call might time out | Timeout (TimeLimiter) |
| Dependency has sustained failure | Circuit Breaker |
| Transient failures worth retrying | Retry with backoff + jitter |
| One dependency must not starve others | Bulkhead (thread pool isolation) |
| Protect a downstream from overload | Rate Limiter |
| Service can function without the dep | Fallback |

---

## Syntax at a Glance

| Class / Annotation | Purpose |
|---|---|
| `@CircuitBreaker(name, fallbackMethod)` | Applies circuit breaker; routes to fallback on open |
| `@Retry(name, fallbackMethod)` | Retries on configured exceptions |
| `@TimeLimiter(name, fallbackMethod)` | Enforces a duration limit |
| `@Bulkhead(name, fallbackMethod)` | Limits concurrent calls |
| `@RateLimiter(name, fallbackMethod)` | Limits calls per period |
| `CircuitBreakerConfig` | Builder for custom thresholds |
| `RetryConfig` | Builder for retry count, intervals, exceptions |
| `WebClient.Builder` | Reactive HTTP client builder |
| `@Retryable` | Spring Retry annotation (alternative to Resilience4j) |
| `@Recover` | Fallback method for `@Retryable` |
| `resilience4j.circuitbreaker.*` | YAML config namespace |

---

## Code Examples

### A. Circuit breaker with fallback
```java
@Service
public class RecommendationClient {

    private final WebClient webClient;

    public RecommendationClient(WebClient.Builder builder) {
        this.webClient = builder.baseUrl("https://recommendations.internal").build();
    }

    @CircuitBreaker(name = "recommendations", fallbackMethod = "emptyFallback")
    public List<String> getRecommendations(String userId) {
        return webClient.get()
            .uri("/recommendations/{userId}", userId)
            .retrieve()
            .bodyToMono(new ParameterizedTypeReference<List<String>>() {})
            .block();
    }

    private List<String> emptyFallback(String userId, Exception ex) {
        log.warn("Recommendations unavailable for {}: {}", userId, ex.getMessage());
        return Collections.emptyList();
    }
}
```

### B. Retry with exponential backoff (YAML config)
```yaml
resilience4j:
  retry:
    instances:
      payment:
        max-attempts: 3
        wait-duration: 200ms
        exponential-backoff-multiplier: 2
        randomized-wait-factor: 0.3
        retry-exceptions:
          - java.io.IOException
          - org.springframework.web.client.ResourceAccessException
        ignore-exceptions:
          - com.example.PaymentDeclinedException
```

### C. Circuit breaker configuration (YAML)
```yaml
resilience4j:
  circuitbreaker:
    instances:
      payment:
        failure-rate-threshold: 50
        slow-call-rate-threshold: 60
        slow-call-duration-threshold: 700ms
        wait-duration-in-open-state: 10s
        minimum-number-of-calls: 10
        permitted-number-of-calls-in-half-open-state: 5
```

### D. Timeout + circuit breaker composed
```java
@TimeLimiter(name = "payment", fallbackMethod = "timeoutFallback")
@CircuitBreaker(name = "payment", fallbackMethod = "paymentFallback")
public CompletableFuture<PaymentResult> charge(PaymentRequest request) {
    return CompletableFuture.supplyAsync(() -> paymentGateway.charge(request));
}

private CompletableFuture<PaymentResult> timeoutFallback(PaymentRequest req, TimeoutException ex) {
    return CompletableFuture.completedFuture(PaymentResult.timedOut(req.orderId()));
}
```

---

## Problems It Solves

1. **Thread exhaustion cascade** — a slow dependency holds threads. Without timeouts, all 200 Tomcat threads become blocked and your service freezes.
2. **Retry amplification** — without jitter and circuit breakers, simultaneous retries from all clients hammer a recovering dependency and prevent recovery.
3. **Uncontrolled failure propagation** — one slow service causes all services that call it to slow down. Circuit breakers contain failure and shed load.
4. **Missing fallback visibility** — without metrics on circuit breaker state and fallback activations, you cannot tell when a service is running in degraded mode.
5. **Configuration scattered in code** — Resilience4j YAML config externalises thresholds so ops can tune without redeploying.

---

## Methods and APIs

**CircuitBreakerConfig (programmatic)**
- `failureRateThreshold(float)` — % failures to open
- `slowCallRateThreshold(float)` / `slowCallDurationThreshold(Duration)`
- `waitDurationInOpenState(Duration)`
- `minimumNumberOfCalls(int)`

**RetryConfig**
- `maxAttempts(int)`, `waitDuration(Duration)`
- `exponentialBackoff(multiplier, maxDelay)`
- `retryOnException(predicate)` / `ignoreExceptions(classes...)`

**WebClient**
- `.get()/.post()` → `RequestBodySpec`
- `.uri(template, vars)` — path with variables
- `.retrieve()` — trigger the call
- `.bodyToMono(Class<T>)` — single response
- `.bodyToFlux(Class<T>)` — streaming response
- `.onStatus(predicate, handler)` — handle error status codes

---

## Best Practices

1. **Apply timeout first, then retry, then circuit breaker** — these compose in order; timeout ensures you never wait forever, retry handles transient blips, circuit breaker handles sustained failure.
2. **Never retry on 4xx** — `400`, `401`, `403`, `404` are deterministic failures; retrying wastes resources.
3. **Always add jitter to retry backoff** — without jitter, all clients retry at the same interval — synchronised thundering herd.
4. **Use `TimeLimiter` with `CircuitBreaker` together** — `CircuitBreaker` counts slow calls as failures; you need a `TimeLimiter` to bound how long each call can take.
5. **Expose breaker state as a metric and alert on it** — if a circuit breaker is open for more than N seconds, that is a production incident.

---

## Gotchas and Pitfalls

1. **Fallback method signature must match** — the fallback method must have the same return type and all the same parameters as the original, plus an `Exception` parameter at the end.
2. **`@Retry` + `@CircuitBreaker` interaction** — retries are counted as failures by the circuit breaker. 3 retries on every call will open the breaker very quickly if they all fail.
3. **Bulkhead size too small** — if `maxConcurrentCalls` is set too low, legitimate traffic gets `BulkheadFullException`. Tune based on observed peak concurrency, not an arbitrary small number.
4. **`CompletableFuture` required for `@TimeLimiter`** — `@TimeLimiter` only works with async returns (`CompletableFuture`). On a blocking method it has no effect.
5. **Missing Resilience4j actuator endpoints** — without `resilience4j-spring-boot3` actuator dependency, the circuit breaker state is not visible in `/actuator/health` or `/actuator/metrics`.

---

## Recall Drills

1. Write a `@CircuitBreaker` method with a fallback from memory.
2. Explain why you should never retry on `400 Bad Request`.
3. Explain the retry storm problem and how jitter prevents it.
4. Explain the correct composition order: timeout, retry, circuit breaker.
5. Write the YAML configuration for a circuit breaker with 50% failure threshold and 10s open duration.

---

## References

- Resilience4j Docs: https://resilience4j.readme.io/docs/getting-started
- Spring WebClient: https://docs.spring.io/spring-framework/reference/web/webflux-webclient.html
- Spring Retry: https://docs.spring.io/spring-retry/docs/current/reference/html/
