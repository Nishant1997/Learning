# Resilience and External Integrations — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: basic resilience concepts, Resilience4j familiarity, HTTP client options.*

**Q1. What is a timeout and why is it critical in a distributed service?**
> A timeout is the maximum time you wait for an external call to complete before giving up. Without timeouts, a slow downstream service causes your thread to hang indefinitely — under load, all threads become blocked and your service stops responding entirely (thread exhaustion).

**Q2. What is a circuit breaker?**
> A circuit breaker monitors recent call outcomes. When failures exceed a threshold, it opens and immediately rejects further calls without waiting for a timeout — stopping the cascade and giving the dependency time to recover. After a wait period, it enters half-open and allows trial requests.

**Q3. What is the difference between `RestTemplate` and `WebClient`?**
> `RestTemplate` is synchronous and blocking — the calling thread waits for the HTTP response. `WebClient` is non-blocking and reactive — the thread is released while waiting. Prefer `WebClient` for new development; `RestTemplate` is in maintenance mode.

**Q4. What is `@Retryable` in Spring Retry?**
> `@Retryable(retryFor = IOException.class, maxAttempts = 3)` on a method causes Spring to automatically retry it when the specified exception occurs, up to the max attempt count. Pair it with `@Recover` to define fallback behaviour when all retries are exhausted.

**Q5. What is a fallback and when should you use it?**
> A fallback is a degraded or cached response returned when a dependency call fails. Use it when your service can function with reduced features without the dependency — for example returning "price unavailable" instead of failing the whole checkout.

---

## Level 2: Mid-Level (2–5 years)
*Tests: retry configuration, circuit breaker tuning, exception classification.*

**Q1. What is a retry storm and how do you prevent it?**
> When a dependency degrades, all clients retry simultaneously — amplifying load on an already-struggling service. Prevent it with: bounded retry attempts (max 2–3), exponential backoff with random jitter so retries do not synchronise, and a circuit breaker that stops retrying after sustained failures.

**Q2. What types of exceptions should NOT be retried and why?**
> Do not retry on `400 Bad Request`, `401`, `403`, or `404` — these are deterministic failures that will not succeed on retry. Retry only on transient errors: network I/O failures, `503 Service Unavailable`, and timeouts.

**Q3. How do you configure a Resilience4j circuit breaker?**
> Key settings: `failureRateThreshold` (% failures to open, e.g. 50%), `slowCallRateThreshold` (% slow calls to open, e.g. 60%), `slowCallDurationThreshold` (what counts as slow, e.g. 700ms), `waitDurationInOpenState` (how long to stay open, e.g. 10s), `minimumNumberOfCalls` (minimum sample before evaluating, e.g. 10).

**Q4. What is bulkhead isolation?**
> Bulkheads limit the concurrency allocated to one external dependency — preventing one slow dependency from consuming all available threads. Resilience4j `Bulkhead` limits concurrent calls; `ThreadPoolBulkhead` uses a dedicated thread pool. If the bulkhead is full, new calls immediately get `BulkheadFullException` instead of queuing.

**Q5. What metrics tell you resilience policies are working?**
> `circuitbreaker.calls{outcome=success/error/timeout}`, `circuitbreaker.state{state=open/half_open/closed}`, `retry.calls{kind=successful_with_retry/failed_with_retry}`, `bulkhead.available_concurrent_calls`. Alert on: breaker open time exceeding SLO, retry volume exceeding baseline 2x.

---

## Level 3: Senior (5–8 years)
*Tests: cascading failure diagnosis, timeout budget design, fallback safety.*

**Q1. Your downstream dependency slows to 2s p95. Walk through what happens without resilience and with it.**
> Without resilience: every thread waits 2s. At 100 req/s with 200 Tomcat threads, threads saturate in 2s. New requests queue, then timeout. Cascade spreads to all callers. With resilience: a 350ms timeout fires first — thread released quickly. Circuit breaker opens at 50% failure rate — subsequent calls get `CallNotPermittedException` immediately and route to fallback within milliseconds. Your service stays responsive; customers see a degraded message, not a frozen UI.

**Q2. How do you design a timeout budget across a multi-hop service chain?**
> Budget end-to-end from the user-facing SLO (e.g. 1200ms). Allocate per hop working inward: API gateway 50ms overhead, Service A 100ms own processing + 350ms for Service B, Service B 80ms processing + 200ms for Service C. Timeouts must be shorter at each hop than the remaining budget. Propagate deadlines via headers so downstream services know how much time remains.

**Q3. Design a fallback that is genuinely safe and does not cause data inconsistency.**
> Safe fallback criteria: (1) it does not write partial state — it returns cached/degraded read-only data or rejects cleanly; (2) it is idempotent; (3) it clearly marks degradation in the response. Unsafe example: returning `price=0` silently for inventory failures causes orders at wrong prices. Safe alternative: return `available=false` (conservative), log the activation, and alert.

**Q4. Write the RFC summary for a cascading failure caused by a missing circuit breaker on a non-critical service.**
> Root cause: `RecommendationClient` had no timeout or circuit breaker. A 3s latency spike caused thread exhaustion in `CheckoutService`, cascading to the API gateway. Impact: 30 minutes, 100% checkout failure. Remediations: (1) Add timeout (300ms) and circuit breaker on all external clients immediately. (2) Mandatory Resilience4j configuration in team's service template. (3) Add per-dependency latency and error-rate dashboards. (4) Quarterly chaos engineering exercises.

---

## Level 4: Staff / Principal (8+ years)
*Tests: resilience strategy per dependency, platform governance.*

**Q1. You are onboarding 3 external dependencies with different SLAs. Design the resilience strategy for each.**
> Classify each: (A) Critical path (payment): tight timeout 300ms, 1 retry, aggressive breaker, no async — errors bubble up. (B) Enrichment (catalog): medium timeout 500ms, 2 retries with jitter, breaker, fallback to stale cached data. (C) Non-critical (recommendations): short timeout 150ms, 0 retries, breaker, fallback to empty list. Document thresholds in a resilience specification per dependency. Test with chaos injection in staging.

---

## Level 5: Distinguished Engineer
*Tests: service mesh vs library-level resilience, fundamentals.*

**Q1. At what point does Resilience4j configuration become insufficient and you need service mesh-level resilience?**
> Library-level resilience is code-coupled — every team must configure it, it only covers calls the code makes explicitly, and it is invisible to ops teams. Service mesh resilience (Istio/Envoy) is infrastructure-level: applied uniformly to all traffic out of a pod, configurable by platform teams without code changes. Use library-level when teams need fine-grained per-exception policies or are not on Kubernetes. Use service mesh for uniform policy enforcement across 50+ services. In practice, many mature platforms use both — mesh for baseline policies, library for application-specific exception handling.
