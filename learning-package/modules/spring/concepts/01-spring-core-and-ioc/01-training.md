# Spring Core and IoC - Training

## Objective
Learn Spring Core in a way that you can build services, debug wiring issues, and recall key APIs quickly.

## 1) Concepts You Must Understand

1. IoC means object creation and dependency wiring are managed by the container.
2. Dependency Injection means your class receives dependencies, instead of creating them internally.
3. Constructor injection is preferred because dependencies are explicit and test-friendly.
4. Bean scope controls lifecycle and sharing (`singleton`, `prototype`, request scope when needed).
5. Configuration should be explicit and grouped by concern.

## 2) Code: How To Use It

### A. Constructor injection
```java
@Service
public class BillingService {

	private final PaymentClient paymentClient;

	public BillingService(PaymentClient paymentClient) {
		this.paymentClient = paymentClient;
	}

	public String charge(String orderId) {
		return paymentClient.charge(orderId);
	}
}
```

### B. Configuration class and bean definition
```java
@Configuration
public class ClientConfig {

	@Bean
	public PaymentClient paymentClient() {
		return new HttpPaymentClient("https://payments.example");
	}
}
```

### C. Multiple implementations with qualifier
```java
public interface NotificationSender {
	void send(String message);
}

@Component("emailSender")
class EmailSender implements NotificationSender {
	public void send(String message) { }
}

@Component("smsSender")
class SmsSender implements NotificationSender {
	public void send(String message) { }
}

@Service
class AlertService {
	private final NotificationSender sender;

	AlertService(@Qualifier("emailSender") NotificationSender sender) {
		this.sender = sender;
	}
}
```

## 3) Widely Used Methods and Annotations

Core annotations:
1. `@Component`, `@Service`, `@Repository`, `@Controller`
2. `@Configuration`, `@Bean`
3. `@Qualifier`, `@Primary`, `@Profile`

Bean and context utilities:
1. `ApplicationContext#getBean(...)`
2. `ObjectProvider<T>#getIfAvailable()`
3. `@ConfigurationProperties` for typed config

Lifecycle hooks used often:
1. `@PostConstruct`
2. `@PreDestroy`

## 4) Recall Drills

1. Explain IoC vs DI in one minute.
2. Write one constructor-injected service from memory.
3. Explain when to use `@Bean` over `@Component`.
4. Explain how `@Qualifier` solves multi-bean ambiguity.

## 5) References

1. Spring Framework IoC Container: https://docs.spring.io/spring-framework/reference/core/beans.html
2. Spring Bean Scopes: https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html
3. Spring Boot Externalized Configuration: https://docs.spring.io/spring-boot/reference/features/external-config.html
