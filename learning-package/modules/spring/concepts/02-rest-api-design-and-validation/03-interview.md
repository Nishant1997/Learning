# REST API Design and Validation - Interview

## Questions You Should Answer Clearly
1. How do you evolve an API without breaking clients?
2. Why should entities not be returned directly from controllers?
3. How do you design a stable error code taxonomy?
4. How do you validate nested payloads and report field-level errors?

## Strong Answer Signals
1. Mentions backward compatibility and migration windows.
2. Mentions `@Valid`, centralized advice, and contract tests.
3. Connects API decisions to operations and client reliability.

## Coding Examples You Can Explain

```java
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderResponse(String orderId, String status, Instant createdAt, String deprecationNotice) {}

@GetMapping("/{id}")
OrderResponse get(@PathVariable String id, @RequestHeader(value = "X-Api-Version", required = false) String version) {
	Order order = service.get(id);
	String notice = "v1 field 'status' will be replaced by 'state' in next major version";
	return new OrderResponse(order.id(), order.status(), order.createdAt(), "v1".equals(version) ? notice : null);
}
```

```java
@WebMvcTest(OrderController.class)
class OrderContractTest {
	@Autowired MockMvc mvc;

	@Test
	void createOrderReturnsStableErrorEnvelope() throws Exception {
		mvc.perform(post("/v1/orders")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
	}
}
```

Confidence Boost: Interviewers trust answers that include compatibility strategy plus a test proving contract stability.

## Try It Yourself (10-15 min)
1. Give a two-minute answer on backward-compatible API evolution with one real example.
2. Draft a stable error code list for 5 common failures in an order API.
3. Explain why exposing entities directly from controllers is risky in production.
