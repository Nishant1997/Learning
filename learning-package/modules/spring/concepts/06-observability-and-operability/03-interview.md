# Observability and Operability - Interview

## Questions You Should Answer Clearly
1. What metrics do you add first for a new endpoint and why?
2. How do you avoid high-cardinality metric issues?
3. How do you correlate logs, traces, and metrics during incidents?
4. What should trigger an automatic rollback in canary rollout?

## Strong Answer Signals
1. Explains tradeoffs between visibility and telemetry cost.
2. Mentions concrete SLO-driven thresholds.
3. Shows how instrumentation accelerates incident recovery.

## Coding Examples You Can Explain

```java
@Timed(value = "http.server.orders.create", percentiles = {0.5, 0.95, 0.99})
@PostMapping("/v1/orders")
public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
	return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
}
```

```java
@Bean
ObservationFilter lowCardinalityConventions() {
	return context -> {
		context.addLowCardinalityKeyValue(KeyValue.of("service", "order-service"));
		context.addLowCardinalityKeyValue(KeyValue.of("endpoint", "create-order"));
		return context;
	};
}
```

Confidence Boost: These examples show you can instrument latency and keep tags low-cardinality, which is a core production concern.

## Try It Yourself (10-15 min)
1. Explain golden signals for one endpoint and why each matters.
2. Give one bad high-cardinality tag example and a corrected alternative.
3. Describe your rollback trigger for canary based on SLO and error budget burn.
