# Logging Best Practices — Interview Questions

---

## Level 1: Junior (0–2 years)

---

**Q1: Which log level should you use when payment fails unexpectedly?**

Use `ERROR`, because a core operation failed and needs action.

---

**Q2: What should a useful error log include?**

At minimum:
- Business identifier (`orderId`, `userId`)
- What operation failed
- Exception message and stack trace

---

**Q3: Why is logging passwords dangerous?**

Logs are copied to many systems (SIEM, backups, dashboards). If secrets are logged, they can be leaked widely. Never log passwords, tokens, credit card numbers, SSNs, or private keys.

---

**Q4: What's the difference between INFO and DEBUG?**

- `INFO`: important service/business events (always useful in prod)
- `DEBUG`: temporary diagnostics during investigation (usually off in prod)

---

**Q5: Why avoid logging inside a tight loop?**

Logging is I/O heavy. Logging per item in large loops creates massive disk/network overhead, increasing latency and cost.

---

## Level 2: Mid-Level (2–5 years)

---

**Q1: What is structured logging and why is it better than plain text logs?**

Structured logging emits key-value fields (often JSON), making logs searchable and aggregatable.

```json
{
  "event": "order_create_failed",
  "orderId": "o-123",
  "requestId": "r-456",
  "durationMs": 120,
  "error": "Timeout"
}
```

Benefits: easier filtering, metrics extraction, dashboarding, and cross-service correlation.

---

**Q2: What is MDC and when do you use it?**

MDC (Mapped Diagnostic Context) stores per-request metadata (e.g., `requestId`) so every log line automatically includes it.

```java
MDC.put("requestId", requestId);
try {
    service.process();
} finally {
    MDC.clear(); // critical in thread pools
}
```

Use it in web filters/interceptors at request boundaries.

---

**Q3: How do you choose between WARN and ERROR?**

- `WARN`: unexpected but recoverable (fallback worked, retry succeeded, graceful degradation)
- `ERROR`: operation failed and user/business impact likely

Example:
- Cache miss spike -> `WARN`
- Database unavailable and request fails -> `ERROR`

---

**Q4: What is log cardinality and why does it matter?**

Cardinality = number of unique values for a field (e.g., raw user IDs, request payload hashes). High-cardinality fields increase index size and query cost in observability platforms.

Control cardinality by:
- Logging categories/buckets instead of raw unique values where possible
- Sampling noisy events
- Restricting very high-cardinality fields to DEBUG logs

---

**Q5: How do you rotate logs in production?**

Use size + time rotation with retention limits.

```xml
<rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
  <fileNamePattern>logs/app.%d{yyyy-MM-dd}.%i.log.gz</fileNamePattern>
  <maxFileSize>100MB</maxFileSize>
  <maxHistory>14</maxHistory>
  <totalSizeCap>5GB</totalSizeCap>
</rollingPolicy>
```

---

## Level 3: Senior (5–8 years)

---

**Q1: An endpoint has p99 latency spikes but p50 is normal. How would logs help isolate the issue?**

1. Query by `requestId` for slow requests only
2. Reconstruct event timeline (`start`, dependency calls, retries, failure)
3. Compare with fast request timelines
4. Identify step with largest duration (`db_call_duration_ms`, `gateway_timeout_ms`)

The goal is timeline-based diagnosis, not random log scanning.

---

**Q2: How do you prevent duplicate logs across layers?**

Use boundary logging:
- Inner layers throw typed exceptions with context
- Outer boundary (controller/message handler) logs once with full request context

Avoid logging same exception at repository + service + controller; this creates noise and obscures root cause.

---

**Q3: Design logging for an external API call with retries.**

```java
for (int attempt = 1; attempt <= maxAttempts; attempt++) {
    long start = System.nanoTime();
    try {
        var result = client.call(req);
        log.info("dependency_call_success", "dependency", "Inventory", "attempt", attempt,
                 "durationMs", (System.nanoTime() - start) / 1_000_000);
        return result;
    } catch (TimeoutException e) {
        log.warn("dependency_call_timeout", "dependency", "Inventory", "attempt", attempt,
                 "durationMs", (System.nanoTime() - start) / 1_000_000,
                 "requestId", requestId);
    }
}
log.error("dependency_call_failed_after_retries", "dependency", "Inventory", "attempts", maxAttempts);
```

This gives clear visibility into retry behavior and failure thresholds.

---

**Q4: What logging anti-patterns do you reject in code review?**

1. Logging secrets/PII
2. Logging request/response bodies by default
3. Excessive INFO logs in hot paths
4. Catching generic `Exception` and logging without rethrow/handling
5. Logs without business identifiers or request IDs

---

**Q5: How do you verify a logging strategy before release?**

- Run staging load tests and measure log volume/sec
- Validate all critical paths emit structured context fields
- Ensure alerting queries can find failures by `requestId`/`orderId`
- Security review for forbidden fields
- Confirm retention and rotation settings

---

## Level 4: Staff / Principal (8+ years)

---

**Q1: How do you standardize logging across 30 services with different teams?**

Define a logging contract:
- Mandatory fields: `timestamp`, `level`, `service`, `env`, `requestId`, `event`, `durationMs`
- Event naming convention: `domain_action_result` (e.g., `payment_charge_failed`)
- Shared logging library to enforce schema
- CI lint checks that reject disallowed fields (password/token)

Roll out via platform tooling, not docs alone.

---

**Q2: How do you balance observability and cost?**

Use multi-tier logs:
1. `INFO`: lifecycle + key business events only
2. `DEBUG`: temporarily enabled per package during incident
3. Sampling for high-volume success events
4. Full fidelity for ERROR/WARN
5. Differential retention: 30 days for ERROR/WARN, 7 days for INFO

This keeps incident signal strong while controlling ingestion costs.

---

**Q3: How would you integrate logs with traces and metrics?**

- Propagate trace/span IDs via OpenTelemetry context
- Include `traceId` and `spanId` in every structured log
- Emit metrics for request latency and error counts
- During incident: jump from high metric to trace to logs for exact cause

Logs explain "what happened", traces explain "where", metrics explain "how often/how bad".

---

**Q4: A compliance team asks for immutable audit logs. How do you design this?**

- Separate audit stream from application logs
- Append-only storage (WORM/object lock)
- Signed records (hash chain or per-batch signatures)
- Strict schema with actor/action/resource/timestamp/outcome
- Access controls and retention policy compliant with regulation

Audit logs are not debug logs. They require stronger integrity guarantees.

---

**Q5: How do you measure logging quality as an engineering KPI?**

Possible indicators:
- MTTR trend for sev incidents
- % incidents where root cause identified via logs within 15 min
- % error logs containing required context fields
- duplicate log rate per exception
- security violations found in logs

Improving these metrics means logs are actually useful, not just plentiful.

---

## Level 5: Distinguished Engineer

---

**Q1: Design an observability strategy for 50 microservices processing 100K RPS globally.**

Key architecture:
1. Unified schema for logs/traces/metrics across all services
2. Global correlation IDs + regional partitioning
3. Dynamic sampling (adaptive by error rate and latency anomalies)
4. Tiered storage (hot for 7 days, cold for 180 days)
5. Policy engine for automatic PII redaction and contract enforcement
6. SLO-linked alerting and incident templates

The goal is not "collect everything". The goal is "retrieve decisive evidence fast during incident windows".

---

**Q2: How do you reason about the tradeoff between perfect forensic logs and system latency?**

Logging is part of the request path. More detail can increase tail latency.

Use a control-plane/data-plane split:
- Data plane: minimal critical fields, async non-blocking appenders
- Control plane: temporarily elevate verbosity in scoped, time-boxed windows

This preserves baseline performance and still supports deep incident diagnostics.

---

**Q3: What failures emerge when teams treat logs as their only observability signal?**

- Blind spots from sampling or missing code paths
- High-cardinality query slowness during incidents
- Hard-to-detect performance regressions without metrics
- Poor causal graph understanding without traces

Logs alone are insufficient. Mature systems require the logs + metrics + traces triad.

---

**Q4: How would you build organizational confidence that sensitive data never appears in logs?**

Defense-in-depth:
1. Secure coding guidelines + forbidden patterns list
2. Static analyzers on CI scanning logging calls for sensitive tokens
3. Runtime redaction middleware in logging pipeline
4. Canary tests that inject synthetic secrets and verify they never appear downstream
5. Periodic compliance audits with sampled log datasets

Trust comes from continuously verified controls, not one-time policy docs.

---

**Q5: How do you future-proof logging architecture as AI-assisted systems generate far more telemetry?**

- Move from raw log retention to event modeling (semantic event contracts)
- Invest in high-signal summarization and anomaly detection pipelines
- Preserve raw evidence only for incident windows and regulated domains
- Enforce strict data minimization and retention lifecycle
- Build query abstractions that focus engineers on causal paths rather than raw line search

At very large scale, the bottleneck is not data generation. It's human attention and retrieval quality.
