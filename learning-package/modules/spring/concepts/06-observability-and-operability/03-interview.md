# Observability and Operability — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: log vs metric vs trace, Micrometer basics, Actuator awareness.*

**Q1. What is the difference between a log, a metric, and a trace?**
> A log is a timestamped text record of a discrete event. A metric is a numeric measurement aggregated over time (e.g. request count, p95 latency). A trace is a graph of spans showing the path of a single request through multiple services. Together they form the three pillars of observability.

**Q2. What is MDC and what is it used for?**
> MDC (Mapped Diagnostic Context) is a thread-local key-value store for the logging framework. You add fields like `requestId` to MDC at the start of a request and they are automatically included in every log line for that thread, making request-scoped logs traceable without passing context manually.

**Q3. What does `@Timed` do in Micrometer?**
> `@Timed("my.operation")` on a method registers a `Timer` that records the execution time for every invocation. Set `percentiles = {0.5, 0.95, 0.99}` to publish histogram percentile buckets to your metrics backend.

**Q4. What does Spring Boot Actuator provide?**
> Actuator exposes built-in HTTP endpoints for health checks (`/actuator/health`), metrics (`/actuator/metrics`), beans inspection (`/actuator/beans`), environment configuration (`/actuator/env`), and thread dumps. It requires no extra code — just the `spring-boot-starter-actuator` dependency.

**Q5. What is a health indicator?**
> A health indicator reports the status of one dependency (DB, queue, external service). Spring aggregates all indicators in `/actuator/health`. A status of `DOWN` on any indicator rolls up to `DOWN` overall unless configured otherwise.

---

## Level 2: Mid-Level (2–5 years)
*Tests: golden signals, cardinality, distributed tracing setup, SLO basics.*

**Q1. What are the four golden signals and why do they matter?**
> Latency (how long requests take), Traffic (how many requests), Errors (how many fail), and Saturation (how close resources are to capacity). They are the minimum set of metrics that reveal whether a service is healthy. Dashboard and alert on these first before adding custom metrics.

**Q2. What is high cardinality in metrics and why is it a problem?**
> Cardinality is the number of distinct tag value combinations. High cardinality — tagging metrics with `userId` or full URL path — creates millions of time-series in your metrics backend, exploding storage cost and query latency. Keep tags to low-cardinality values: `endpoint`, `http_method`, `status_code`, `service`.

**Q3. How do you set up distributed tracing in Spring Boot?**
> Add `spring-boot-starter-actuator`, Micrometer Tracing (`micrometer-tracing-bridge-otel`), and an exporter (e.g. Zipkin or OTLP). Configure `management.tracing.sampling.probability=1.0` for full sampling in dev. Spring Boot auto-configures `ObservationRegistry` and propagates W3C TraceContext headers on outbound calls automatically with `WebClient` or `RestClient`.

**Q4. What is the difference between a Counter, Gauge, and Timer in Micrometer?**
> Counter: monotonically increasing count of events (total orders created). Gauge: current value that can go up or down (DB connection pool size, queue depth). Timer: records count + total duration + histogram of individual durations — used for latency measurement.

**Q5. How do you propagate trace context across service boundaries?**
> Spring Boot 3 auto-propagates W3C TraceContext headers (`traceparent`, `tracestate`) on outbound HTTP calls made with `WebClient` or `RestClient`. For Kafka, use `KafkaTemplate` with propagation headers. Accept the incoming `traceparent` header and Spring automatically continues the trace span.

---

## Level 3: Senior (5–8 years)
*Tests: real incident triage workflow, observability cost management, SLO alerting.*

**Q1. You are on-call. Alert fires: `checkout.latency.p95 > 800ms`. Walk through your triage.**
> Step 1: Check error rate — is this pure latency or are errors also rising? Step 2: Narrow scope — which endpoint/region/deployment? Step 3: Open traces for high-latency requests — check which downstream span contributes most. Step 4: Check that dependency's health and circuit breaker state. Step 5: Correlate with recent deployment (canary metric comparison). Step 6: If dependency degraded, trigger fallback or roll back. Step 7: Document timeline for post-mortem.

**Q2. Your service generates 3 GB of logs per hour but incidents still take 2 hours to diagnose. What is wrong?**
> High volume with low signal value. Common causes: DEBUG level in production, logging every cache hit/miss, logging full request/response bodies. Fix: set log level to `WARN`/`ERROR` in production; add structured JSON logging with `requestId`, `userId`, `endpoint`, `duration`, `outcome` so logs are searchable; define log taxonomy — only log security decisions, failures, and key business events.

**Q3. Explain how Micrometer's Observation API bridges metrics, traces, and logs.**
> The `Observation` API (Micrometer 1.10+) creates a single instrumentation point that simultaneously records a metric (timer), a trace span, and emits lifecycle events for logging. You create an `Observation`, start it, execute your code, and stop it. The registered `ObservationHandler` implementations each react: one records the timer, one creates a span, one logs the event — one instrumentation call instead of three separate calls.

**Q4. How do you design trace sampling to balance visibility with cost?**
> Head-based sampling: decide at the root span. Simple but may miss rare errors. Tail-based sampling: collect all spans, decide after the trace completes — sample 100% of error traces, 5% of success traces. In practice: use 100% in dev/staging, tail-based in production via OpenTelemetry Collector, with always-sample for errors and slow traces.

---

## Level 4: Staff / Principal (8+ years)
*Tests: observability strategy design, SLO error-budget management.*

**Q1. Design the observability strategy for a new critical service from scratch.**
> Start with SLOs: define availability (e.g. 99.95%) and latency (p99 < 400ms) targets. Then work backward. Metrics: four golden signals per endpoint + DB pool saturation + dependency error rates. Traces: spans on every external call and DB query with `requestId` propagation. Logs: structured JSON, `WARN`/`ERROR` only, mandatory fields `requestId`, `endpoint`, `outcome`, `duration`. Alerts: SLO burn-rate alerts (fast 5m/1h window + slow 30m/6h window) with runbook links. Dashboard: one canonical dashboard per service with latency waterfall, error budget panel, and dependency health.

**Q2. Your SLO error-budget burn rate is spiking. How do you investigate?**
> Step 1: Identify which SLI is burning (latency or error rate?). Step 2: Correlate with deployments (canary metric). Step 3: Trace the spike to a specific dependency or endpoint. Step 4: If canary, roll back immediately; if dependency, trigger fallback/breaker. Step 5: Communicate status. Step 6: Post-mortem — determine if the alert threshold caught it early enough.

---

## Level 5: Distinguished Engineer
*Tests: observability limits, AIOps, per-domain signal design.*

**Q1. At what point does per-service observability become insufficient? What is the difference between observability, operational intelligence, and AIOps?**
> Per-service observability breaks down when you have 300+ services with different owners, alert fatigue sets in, and no one person sees cross-service patterns. Observability (metrics/logs/traces) tells you what happened. Operational intelligence correlates signals across services to surface patterns humans cannot see in dashboards: anomaly detection, automatic dependency mapping, intelligent alert grouping. AIOps applies ML to predict failures before they occur based on historical patterns. The progression: instrument → centralise → correlate → predict. Most organisations stall at centralise because the data quality and schema consistency needed for ML is expensive to maintain.
