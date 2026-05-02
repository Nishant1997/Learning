# Observability and Operability - Training

## Objective
Learn instrumentation in Spring so you can find and fix production issues quickly.

## 1) Concepts You Must Understand

1. Metrics answer how much and how often.
2. Traces answer where time is spent across service calls.
3. Logs answer what happened with detailed context.
4. Correlation id or trace id is required to connect these signals.
5. Low-cardinality tags keep metrics queryable and affordable.

## 2) Code: How To Use It

### A. Micrometer counter and timer
```java
@Service
public class OrderMetricsService {

	private final MeterRegistry meterRegistry;

	public OrderMetricsService(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	public void recordSuccess(String endpoint, long durationMs) {
		Counter.builder("orders.success.count")
			.tag("endpoint", endpoint)
			.register(meterRegistry)
			.increment();

		Timer.builder("orders.latency")
			.tag("endpoint", endpoint)
			.register(meterRegistry)
			.record(durationMs, TimeUnit.MILLISECONDS);
	}
}
```

### B. Custom trace span with OpenTelemetry
```java
@Service
public class PaymentTraceService {

	private final Tracer tracer;

	public PaymentTraceService(Tracer tracer) {
		this.tracer = tracer;
	}

	public void callDependency() {
		Span span = tracer.spanBuilder("payment.dependency.call").startSpan();
		try (Scope ignored = span.makeCurrent()) {
			// call external dependency
		} finally {
			span.end();
		}
	}
}
```

### C. Structured log fields guideline
```text
timestamp, level, service, endpoint, status, durationMs, requestId, traceId, errorCode
```

## 3) Widely Used Methods and Annotations

Micrometer:
1. `Counter.builder(...).register(...).increment()`
2. `Timer.builder(...).register(...).record(...)`
3. `MeterRegistry`

Tracing:
1. `Tracer.spanBuilder(...)`
2. `Span.startSpan()` and `Span.end()`
3. context propagation with trace identifiers

Spring actuator endpoints commonly used:
1. `/actuator/health`
2. `/actuator/metrics`
3. `/actuator/prometheus` (if Prometheus enabled)

## 4) Recall Drills

1. List the 3 golden signals you would add first for a new endpoint.
2. Explain why `userId` is a dangerous metrics tag.
3. Write one counter and one timer snippet from memory.
4. Explain how you go from alert to trace to log evidence.

## 5) References

1. Spring Boot Actuator: https://docs.spring.io/spring-boot/reference/actuator/
2. Micrometer Docs: https://micrometer.io/docs
3. OpenTelemetry Java: https://opentelemetry.io/docs/languages/java/
