# Spring Core and IoC - Production

## Common Production Failures
1. Hidden dependencies via field injection make services hard to reason about and break tests.
2. Heavy startup due to broad component scanning and unnecessary bean creation.
3. Configuration drift across environments due to ad-hoc property handling.

## Production Practices
1. Use constructor injection exclusively for mandatory dependencies.
2. Keep configuration explicit and grouped by concern (`db`, `http`, `messaging`).
3. Use typed properties (`@ConfigurationProperties`) over scattered `@Value` usage.
4. Add startup health checks for critical beans and external connections.

## Coding Examples

```java
@ConfigurationProperties(prefix = "payment.gateway")
public record PaymentGatewayProperties(Duration timeout, URI baseUrl) {}

@Configuration
@EnableConfigurationProperties(PaymentGatewayProperties.class)
class PaymentConfig {
	@Bean
	PaymentClient paymentClient(PaymentGatewayProperties props, WebClient.Builder builder) {
		return new PaymentClient(
				builder.baseUrl(props.baseUrl().toString())
						.build(),
				props.timeout()
		);
	}
}

@Service
class CheckoutService {
	private final InventoryService inventoryService;
	private final PaymentClient paymentClient;

	CheckoutService(InventoryService inventoryService, PaymentClient paymentClient) {
		this.inventoryService = inventoryService;
		this.paymentClient = paymentClient;
	}
}
```

```java
@Component
class StartupVerifier {
	private final DataSource dataSource;

	StartupVerifier(DataSource dataSource) {
		this.dataSource = dataSource;
	}

	@EventListener(ApplicationReadyEvent.class)
	void verifyConnection() throws SQLException {
		try (Connection c = dataSource.getConnection()) {
			if (!c.isValid(2)) {
				throw new IllegalStateException("Database connection is not valid at startup");
			}
		}
	}
}
```

Confidence Boost: These patterns make dependency graphs explicit, reduce startup surprises, and keep environment config predictable.

## Operational Checklist
1. Cold-start and warm-start timings are measured per deploy.
2. Bean graph changes are reviewed in PR for critical services.
3. Secrets are externalized and never hardcoded in bean configs.

## Try It Yourself (15-20 min)
1. Refactor one service from field injection to constructor injection and run tests.
2. Introduce a typed configuration object using `@ConfigurationProperties` for one integration.
3. Add a startup verifier for one critical dependency and define the expected failure behavior.
