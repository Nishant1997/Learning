# Observability and Operability - Production

## Common Production Failures
1. High-cardinality tags explode metrics cost and query latency.
2. Missing correlation id blocks cross-service incident analysis.
3. Logs contain noise but miss key business and failure context.

## Production Practices
1. Define golden signals per service and dependency.
2. Keep tags stable and low-cardinality.
3. Add one canonical dashboard per critical endpoint.
4. Tie alerts to SLO violations and clear runbooks.

## Coding Examples

```java
@Component
class CheckoutMetrics {
	private final Counter checkoutSuccess;
	private final Counter checkoutFailure;

	CheckoutMetrics(MeterRegistry registry) {
		this.checkoutSuccess = Counter.builder("checkout.requests")
				.tag("result", "success")
				.register(registry);
		this.checkoutFailure = Counter.builder("checkout.requests")
				.tag("result", "failure")
				.register(registry);
	}

	void markSuccess() { checkoutSuccess.increment(); }
	void markFailure() { checkoutFailure.increment(); }
}
```

```java
@Component
class CorrelationFilter extends OncePerRequestFilter {
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String requestId = Optional.ofNullable(request.getHeader("X-Request-Id"))
				.orElse(UUID.randomUUID().toString());
		MDC.put("requestId", requestId);
		response.setHeader("X-Request-Id", requestId);
		try {
			chain.doFilter(request, response);
		} finally {
			MDC.remove("requestId");
		}
	}
}
```

Confidence Boost: These snippets create immediate visibility for success/failure trends and cross-service incident tracing.

## Operational Checklist
1. Every alert has owner, threshold rationale, and runbook.
2. Trace sampling policy preserves incident visibility.
3. Log retention and redaction policy passes compliance review.

## Try It Yourself (15-20 min)
1. Add two counters and one latency timer for a critical endpoint.
2. Propagate correlation id through one request flow and verify it appears in logs.
3. Define one SLO alert with threshold, owner, and runbook link.
