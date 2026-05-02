# Reliability Patterns — Circuit Breaker, Retry, Timeout, Bulkhead, Rate Limiting

---

## 1. What It Is and the Problem It Solves

In a distributed system, failures are inevitable. The goal is not to prevent failures but to **fail gracefully** — ensuring one service's failure doesn't cascade to take down everything.

```
Without reliability patterns:
  API Gateway → Order Service → Payment Service → Bank API (down)
                    │               │
                250 threads    250 threads
                all blocked    all blocked
                waiting for   waiting (30s default timeout)
                Payment

  Bank API is down for 2min → Payment Service thread pool exhausted
  → Payment Service cannot handle any request
  → Order Service thread pool fills up waiting for Payment
  → API Gateway thread pool fills up
  → Entire system down because of one external dependency

With reliability patterns:
  Circuit breaker detects Bank API failures → opens circuit
  → Payment Service immediately returns "service unavailable" or fallback
  → Order Service gets fast failure, not slow hang
  → Order threads freed quickly → system remains responsive
```

---

## 2. Timeout

The most basic and most important pattern. **Never wait forever.**

```java
// RestTemplate with timeout
@Bean
public RestTemplate restTemplate() {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofSeconds(1));  // Connection timeout
    factory.setReadTimeout(Duration.ofSeconds(5));     // Read (response) timeout
    return new RestTemplate(factory);
}

// WebClient (reactive)
WebClient webClient = WebClient.builder()
    .baseUrl("http://payment-service")
    .clientConnector(new ReactorClientHttpConnector(
        HttpClient.create()
            .responseTimeout(Duration.ofSeconds(5))
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 1000)
    ))
    .build();
```

**Timeout budgets**: set timeout tighter at each downstream hop.
```
User request budget: 3000ms
  API Gateway timeout: 2900ms
    Order Service timeout to Payment: 2000ms
      Payment Service timeout to Bank API: 1500ms
```
This ensures each layer has time to add its own response before the parent times out.

---

## 3. Retry with Exponential Backoff and Jitter

Retry transient failures (network hiccup, brief service restart). **Do not retry non-transient errors (4xx, invalid requests).**

```java
// Resilience4j Retry
RetryConfig retryConfig = RetryConfig.custom()
    .maxAttempts(3)
    .waitDuration(Duration.ofMillis(500))
    .retryExceptions(ConnectException.class, TimeoutException.class)
    .ignoreExceptions(IllegalArgumentException.class)  // Don't retry 4xx
    .exponentialBackoffMultiplier(2)   // 500ms, 1000ms, 2000ms
    .build();

// Jitter prevents thundering herd: multiple services don't retry simultaneously
RetryConfig withJitter = RetryConfig.custom()
    .maxAttempts(3)
    .intervalFunction(IntervalFunction.ofExponentialRandomBackoff(500, 2, Duration.ofSeconds(10)))
    // With jitter: ~500ms, ~750-1250ms, ~1500-2500ms
    .build();
```

**Retry anti-patterns:**
- Retrying on 4xx (client error) — pointless, wastes load on a server that will always reject
- Retrying without backoff — thundering herd on a struggling service
- Retrying in every layer — retry at Order Service + retry at Payment Service + retry at Bank SDK = exponential explosion of attempts

---

## 4. Circuit Breaker

Modeled after electrical circuit breakers. After N failures, "open" the circuit (stop calling), allow the service to recover, then try again.

```
States:
                   ┌────────────────────────────────┐
                   ↓                                │
  CLOSED → [failure_rate > threshold] → OPEN       │
     ↑                                   │         │
     │              [wait_duration]       │         │
     │                                   ↓         │
  [success]       HALF-OPEN ← [probe requests]     │
                     │                              │
                [success] → CLOSED ─────────────────┘
                [failure] → OPEN
```

```java
// Resilience4j Circuit Breaker
CircuitBreakerConfig config = CircuitBreakerConfig.custom()
    .slidingWindowType(SlidingWindowType.COUNT_BASED)
    .slidingWindowSize(10)               // Last 10 calls
    .failureRateThreshold(50)            // Open if >50% fail
    .waitDurationInOpenState(Duration.ofSeconds(30)) // Wait 30s before trying
    .permittedNumberOfCallsInHalfOpenState(3) // Probe with 3 calls
    .slowCallDurationThreshold(Duration.ofSeconds(2)) // Slow calls count as failures
    .slowCallRateThreshold(80)           // Open if >80% are slow
    .build();

CircuitBreaker circuitBreaker = CircuitBreakerRegistry.of(config).circuitBreaker("payment");

// Wrap supplier
Supplier<PaymentResponse> supplier = CircuitBreaker.decorateSupplier(circuitBreaker,
    () -> paymentClient.charge(request));

// Execute with fallback
Try.ofSupplier(supplier)
    .recover(CallNotPermittedException.class, ex -> cachedLastResponse)  // Circuit open
    .recover(Exception.class, ex -> PaymentResponse.failed("Unavailable"))
    .get();
```

**Annotation-based (Spring + Resilience4j):**
```java
@Service
public class PaymentService {

    @CircuitBreaker(name = "bankApi", fallbackMethod = "bankApiFallback")
    public PaymentResult chargeCard(ChargeRequest request) {
        return bankApiClient.charge(request);
    }

    public PaymentResult bankApiFallback(ChargeRequest request, CallNotPermittedException ex) {
        // Circuit is open — fail fast, return queued for async processing
        pendingPaymentQueue.add(request);
        return PaymentResult.queued("Payment queued, will process when bank API recovers");
    }
}
```

---

## 5. Bulkhead Pattern

Isolate resource pools so one failing dependency can't exhaust resources used by others. Named after ship bulkheads that isolate hull compartments — one flooded compartment doesn't sink the ship.

```
Without bulkhead:
  Service has 200 threads
  Bank API slow → 150 threads waiting on Bank API
  → Only 50 threads for Inventory Service
  → Inventory calls also start queueing
  → All 200 threads waiting on Bank API → Everything fails

With bulkhead:
  Thread pool for Bank API: 50 threads (isolated)
  Thread pool for Inventory API: 50 threads (isolated)
  General thread pool: 100 threads

  Bank API slow → only its 50 threads affected
  Inventory API operates normally with its 50 threads
  System remains functional for inventory-only operations
```

```java
// Bulkhead with fixed thread pool
BulkheadConfig bulkheadConfig = BulkheadConfig.custom()
    .maxConcurrentCalls(20)      // Max 20 concurrent calls to this service
    .maxWaitDuration(Duration.ofMillis(100))  // Wait max 100ms for a slot
    .build();

// OR: ThreadPoolBulkhead for true isolation
ThreadPoolBulkheadConfig threadPoolConfig = ThreadPoolBulkheadConfig.custom()
    .maxThreadPoolSize(20)
    .coreThreadPoolSize(10)
    .queueCapacity(50)
    .build();

@Bulkhead(name = "bankApi", type = Bulkhead.Type.THREADPOOL, fallbackMethod = "bankFallback")
public CompletableFuture<PaymentResult> charge(ChargeRequest request) {
    return CompletableFuture.completedFuture(bankClient.charge(request));
}

public CompletableFuture<PaymentResult> bankFallback(ChargeRequest request, BulkheadFullException ex) {
    return CompletableFuture.completedFuture(PaymentResult.rejected("System busy, try again"));
}
```

---

## 6. Rate Limiting

Control how many requests a caller can make in a given time window. Protects services from abuse, DDoS, and fair resource allocation.

```java
// Token Bucket with Redis (distributed rate limiter)
public class RedisRateLimiter {
    private final StringRedisTemplate redis;

    public boolean isAllowed(String key, int limit, Duration window) {
        Long count = redis.opsForValue().increment(key);
        if (count == 1) {
            redis.expire(key, window);
        }
        return count <= limit;
    }
}

// Resilience4j RateLimiter (in-process)
RateLimiterConfig config = RateLimiterConfig.custom()
    .limitForPeriod(100)           // 100 requests
    .limitRefreshPeriod(Duration.ofSeconds(1))  // Per second
    .timeoutDuration(Duration.ofMillis(25))     // Wait up to 25ms for a permit
    .build();

@RateLimiter(name = "apiRateLimiter", fallbackMethod = "rateLimitFallback")
public ApiResponse callExternalApi(Request request) {
    return externalApiClient.call(request);
}

public ApiResponse rateLimitFallback(Request request, RequestNotPermitted ex) {
    return ApiResponse.tooManyRequests("Rate limit exceeded, retry after 1s");
}
```

---

## 7. Retry vs Fallback vs Circuit Breaker — Decision Flow

```
Request fails:
  Is it transient (network/timeout)?
    YES → Retry with backoff (up to N times)
      Still failing? → Circuit Breaker opens
        Circuit open → Fallback:
          Do we have cached data? → Return stale but safe data
          Can we queue the request? → Queue + return "accepted"
          Is partial functionality ok? → Degrade gracefully
          None → Return 503 Service Unavailable
    NO (4xx, business rule violation) → Fail immediately, don't retry
```

---

## 8. Available as a Service

| Tool | Notes |
|------|-------|
| **Resilience4j** | Java library; circuit breaker, retry, bulkhead, rate limiter; Spring Boot autoconfigure |
| **Hystrix** | Netflix OSS; deprecated/maintenance mode; replaced by Resilience4j |
| **Istio/Envoy** | Service mesh — retries, circuit breaker at network layer without code changes |
| **AWS API Gateway** | Built-in throttling, rate limiting per API key |
| **Nginx / HAProxy** | Rate limiting at proxy layer |
| **Sentinel (Alibaba)** | Flow control, circuit breaking, system adaptive protection; good for high-throughput |

---

## 9. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Retry amplification** | Every layer retries → one original request becomes 3^3 = 27 attempts at the deepest layer | Retry only at one layer (caller); deeper layers pass failure up |
| **Circuit breaker opens too aggressively** | Too sensitive threshold → healthy service gets circuit-opened on minor blip | Tune slidingWindowSize and threshold with real traffic patterns; set minimum calls before opening |
| **Fallback hides real outage** | Fallback returns stale data → no alert → team doesn't know service is down | Always log + metric fallback invocations; alert on sustained fallback rate > threshold |
| **Bulkhead too small** | 10-thread bulkhead for high-traffic path → most requests rejected | Profile real concurrency needs before setting limits; start generous then tune down |
| **Rate limiter not distributed** | In-process rate limiter at 100 req/s × 10 instances = 1000 req/s actual | Use Redis-based distributed rate limiter for cluster-wide limits; in-process only for per-instance protection |

---

## 10. Interview Tradeoff Q&A

**Q: Walk me through the circuit breaker states and when each transition occurs.**
> Three states: **CLOSED** (normal operation): the circuit passes all requests through; failure count is tracked in a sliding window. When the failure rate exceeds the threshold (e.g., 50% of last 10 calls fail), the circuit **OPENS**. **OPEN**: all requests are rejected immediately (fail-fast) without calling the downstream service; a fallback is invoked. After the configured wait duration (e.g., 30s), the circuit enters **HALF-OPEN**: a configurable number of probe requests are allowed through. If the probes succeed, the circuit closes; if they fail, it opens again. The key benefit: a slow-failing downstream service doesn't keep exhausting threads waiting for timeouts — the circuit breaks quickly.

**Q: What is the difference between retry and circuit breaker, and should you use both?**
> **Retry** handles transient errors — brief network hiccups, momentary service unavailability. It retries the same request a few times with backoff before giving up. **Circuit breaker** handles sustained failures — it tracks failure rate over time and stops calling the service after a threshold is crossed. They complement each other: retry is for brief, self-recovering errors; circuit breaker is for "the service is clearly down, stop wasting time." Use both in sequence: retry wraps the call (3 attempts), circuit breaker wraps the retry (if repeated failures persist, open circuit). Without circuit breaker, retry alone will keep retrying forever even when the service is completely down.

**Q: What is the bulkhead pattern and what problem does it prevent?**
> Bulkhead isolates resource pools (thread pools, connection pools, semaphores) per downstream dependency. Without it: a slow downstream service X exhausts the main thread pool, leaving no threads for calls to healthy services Y and Z. With bulkhead: service X gets its own dedicated thread pool (say 20 threads); even if all 20 are busy waiting on X, the 100 threads for everything else are not affected. Named after ship bulkhead compartments. In practice: use ThreadPoolBulkhead for external I/O calls or when you need true isolation; use Semaphore bulkhead for in-process calls where thread pinning isn't needed.

**Q: How do you design a rate limiter that works across multiple service instances?**
> In-process rate limiters (Resilience4j RateLimiter, token bucket) only limit per-instance. For cluster-wide rate limiting: use **Redis** as the shared counter. For a fixed-window limiter: `INCR key:userId:minute123` + `EXPIRE key 60s` → max N increments per window. For sliding window: Redis sorted set with timestamp as score; ZADD the new request timestamp, remove old entries outside the window, ZCOUNT to check current count. For high-throughput, use **Redis Lua script** (atomic: check + increment in one round trip). At the API Gateway layer (AWS API Gateway, Kong), rate limiting is baked in and handles it transparently across all backend instances.

---

## 11. When NOT to Use

- **Don't retry on 4xx errors**: a 400 Bad Request or 404 Not Found will never succeed on retry — it wastes resources and delays the user.
- **Don't use circuit breakers for calls within the same process**: in-process method calls cannot "fail" (network-style). Circuit breakers are for network I/O.
- **Don't set bulkhead sizes without profiling**: a bulkhead of 5 for a high-traffic path is worse than no bulkhead (it just rejects everything); profile first.
- **Don't rely solely on fallbacks as "good enough"**: stale data or degraded responses are emergency measures, not a substitute for fixing the root cause. Always alert on sustained fallback usage.
