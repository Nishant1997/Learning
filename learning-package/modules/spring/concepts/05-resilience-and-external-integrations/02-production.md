# Resilience and External Integrations — Production Issues

---

## Issue Type 1: Cascading Failure from Slow Dependency

**Symptoms:** Checkout latency spikes from 100ms to 10s. Eventually all requests queue up and fail. The service itself has no bugs — a downstream service is just slow. The entire system goes down, not just the feature using that dependency.

**How to Identify:**
- Check Actuator circuit breaker metrics: `resilience4j.circuitbreaker.calls{kind=slow}` increasing.
- Thread dump: most threads WAITING in an HTTP call to one specific host.
- Dependency service logs show 2-3s response times.

**Debug Steps:**
1. Identify which downstream call is blocking: thread dump + HTTP client metrics.
2. Check if a timeout is configured on that HTTP client.
3. Check if a circuit breaker is wrapping that client call.
4. Check if the service has a fallback.

**Fix / Mitigation:**
```java
// Wrap external call with timeout + circuit breaker
@CircuitBreaker(name = "inventoryService", fallbackMethod = "inventoryFallback")
@TimeLimiter(name = "inventoryService", fallbackMethod = "inventoryTimeoutFallback")
public CompletableFuture<InventoryStatus> checkInventory(String productId) {
    return CompletableFuture.supplyAsync(() ->
        inventoryClient.check(productId));
}

private CompletableFuture<InventoryStatus> inventoryTimeoutFallback(
        String productId, TimeoutException ex) {
    log.warn("Inventory check timed out for {}", productId);
    return CompletableFuture.completedFuture(InventoryStatus.UNKNOWN);
}
```
```yaml
resilience4j:
  timelimiter:
    instances:
      inventoryService:
        timeout-duration: 350ms
  circuitbreaker:
    instances:
      inventoryService:
        failure-rate-threshold: 50
        wait-duration-in-open-state: 10s
        minimum-number-of-calls: 10
```

---

## Issue Type 2: Retry Storm Amplifying a Partial Outage

**Symptoms:** A dependency has a brief 30-second degradation. Instead of recovering, it gets worse. Traffic to the dependency multiplies 3x. The outage extends to 10 minutes because retries prevent recovery.

**How to Identify:**
- Metrics: `retry.calls.total{kind=failed_with_retry}` growing rapidly.
- Dependency's request rate is 2-3x the caller's request rate (retries amplifying).
- No jitter in retry backoff — all retries hit at the same intervals.

**Debug Steps:**
1. Check retry config: is `wait-duration` fixed (no jitter)?
2. Check if a circuit breaker exists — retries should stop activating when the breaker opens.
3. Check `randomized-wait-factor`: jitter spreads retries over a time window.

**Fix / Mitigation:**
```yaml
resilience4j:
  retry:
    instances:
      payment:
        max-attempts: 3
        wait-duration: 200ms
        exponential-backoff-multiplier: 2.0
        randomized-wait-factor: 0.4  # introduces 40% jitter — critical
        retry-exceptions:
          - java.io.IOException
          - org.springframework.web.reactive.function.client.WebClientRequestException
        ignore-exceptions:
          - com.example.payment.PaymentDeclinedException  # 400-class: never retry
          - com.example.payment.InsufficientFundsException
```

---

## Issue Type 3: Circuit Breaker Blocking All Traffic After Brief Spike

**Symptoms:** A brief latency spike at 02:00 AM (e.g. batch job) opens the circuit breaker. Traffic is blocked for 10 minutes. The dependency is actually healthy but the breaker won't close.

**How to Identify:**
- Check `resilience4j.circuitbreaker.state{name=X}` metric — it is `OPEN` long after the spike ended.
- Check `waitDurationInOpenState` — if it is too long, the breaker stays open unnecessarily.
- Check `minimumNumberOfCalls` — if too low (e.g. 5), a brief blip of 3 failures opens the breaker on low traffic.

**Debug Steps:**
1. Correlate the time the breaker opened with your traffic/latency graphs.
2. Check if the `slowCallDurationThreshold` is too aggressive for the call's normal latency.
3. Check if `permittedNumberOfCallsInHalfOpenState` is large enough to confirm recovery.

**Fix / Mitigation:**
```yaml
resilience4j:
  circuitbreaker:
    instances:
      payment:
        failure-rate-threshold: 50
        slow-call-rate-threshold: 60
        slow-call-duration-threshold: 700ms   # > normal p99; only unusual slowness
        wait-duration-in-open-state: 10s      # short enough to recover fast
        minimum-number-of-calls: 20           # needs meaningful sample before opening
        permitted-number-of-calls-in-half-open-state: 5
        sliding-window-type: COUNT_BASED
        sliding-window-size: 20
```

---

## Issue Type 4: WebClient Connection / SSL Errors

**Symptoms:** SSL handshake errors, connection refused, or connection reset. Works with `curl` but fails from the app. Started after a certificate or TLS config change on the target service.

**How to Identify:**
- Enable reactor-netty logging: `logging.level.reactor.netty=DEBUG`.
- Enable SSL debug: add `-Djavax.net.debug=ssl:handshake` to JVM args (staging only).
- Check the certificate chain on the target service using `openssl s_client -connect host:443`.

**Debug Steps:**
1. Is the server certificate self-signed or using a private CA? The JVM truststore does not include private CAs by default.
2. Has the server's certificate been rotated? Look for `PKIX path building failed` in the exception.
3. Is TLS 1.2 required but the server only accepts 1.3? Check server TLS version config.

**Fix / Mitigation:**
```java
// Adding a custom trust store to WebClient (for private CA)
@Bean
public WebClient webClient() throws Exception {
    KeyStore trustStore = KeyStore.getInstance("JKS");
    trustStore.load(new FileInputStream("internal-ca.jks"), "changeit".toCharArray());

    TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    tmf.init(trustStore);

    SSLContext sslContext = SSLContext.getInstance("TLS");
    sslContext.init(null, tmf.getTrustManagers(), null);

    SslContext nettySSL = SslContextBuilder.forClient()
        .trustManager(tmf).build();

    HttpClient httpClient = HttpClient.create()
        .secure(t -> t.sslContext(nettySSL));

    return WebClient.builder()
        .clientConnector(new ReactorClientHttpConnector(httpClient))
        .build();
}
```

---

## Issue Type 5: Fallback Masking Real Problems

**Symptoms:** Metrics look healthy. Error rate is low. But customers see stale or missing data. A dependency has been down for 6 hours and nobody knows because the fallback is silently returning empty responses.

**How to Identify:**
- Check fallback activation metrics: `resilience4j.circuitbreaker.calls{kind=not_permitted}` or custom fallback counters.
- Alerts exist for latency and error rate but not for fallback activation rate.
- Customers report missing recommendations / stale prices / empty search results.

**Debug Steps:**
1. Count fallback activations: is the fallback firing more than baseline?
2. Check circuit breaker state: `OPEN` for >5 minutes = a dependency is down.
3. Check the fallback implementation: does it log a warning? Does it include telemetry?

**Fix / Mitigation:**
```java
// Fallback must log + increment a metric so ops knows the service is degraded
private List<String> emptyFallback(String userId, Exception ex) {
    log.warn("RecommendationService unavailable for user {}: {}", userId, ex.getClass().getSimpleName());

    meterRegistry.counter("recommendations.fallback.activations",
        "reason", ex.getClass().getSimpleName()).increment();

    return Collections.emptyList();  // conservative — return empty, not fake data
}
```
```yaml
# Alert: if fallback fires >5% of the time, page on-call
# Prometheus alert example:
# sum(rate(recommendations_fallback_activations_total[5m])) > 0.05
```
