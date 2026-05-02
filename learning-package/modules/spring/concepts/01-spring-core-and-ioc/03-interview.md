# Spring Core and IoC - Interview

## Questions You Should Answer Clearly
1. Why is constructor injection preferred over field injection?
2. What happens when two beans of the same type exist?
3. How do `@Configuration` and `@Bean` differ from `@Component`?
4. What causes circular dependency errors and how do you fix them safely?

## Strong Answer Signals
1. Mentions testability and explicit dependency contracts.
2. Uses examples with `@Primary`, `@Qualifier`, and profile-based wiring.
3. Explains tradeoffs, not just definitions.

## Coding Examples You Can Explain

```java
public interface PricingStrategy {
	BigDecimal price(Order order);
}

@Component
@Qualifier("standardPricing")
class StandardPricingStrategy implements PricingStrategy {
	public BigDecimal price(Order order) { return order.subtotal(); }
}

@Component
@Qualifier("festivalPricing")
class FestivalPricingStrategy implements PricingStrategy {
	public BigDecimal price(Order order) { return order.subtotal().multiply(new BigDecimal("0.90")); }
}

@Service
class BillingService {
	private final PricingStrategy strategy;

	BillingService(@Qualifier("festivalPricing") PricingStrategy strategy) {
		this.strategy = strategy;
	}
}
```

```java
@Configuration
class ClientConfig {
	@Bean
	@Primary
	RestTemplate defaultRestTemplate() {
		return new RestTemplate();
	}

	@Bean
	@Qualifier("internalApi")
	RestTemplate internalApiTemplate(RestTemplateBuilder builder) {
		return builder.setConnectTimeout(Duration.ofSeconds(1)).build();
	}
}
```

Confidence Boost: If you can walk through why qualifier-based wiring avoids ambiguity and how constructor injection improves tests, your answer stands out.

## Try It Yourself (10-15 min)
1. Explain when to use `@Primary` vs `@Qualifier` using one concrete app scenario.
2. Write two beans of the same interface and show how to wire each one safely.
3. Answer out loud: what circular dependency means and one safe fix strategy.
