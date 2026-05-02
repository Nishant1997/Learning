# Spring Core and IoC — Training

## What Is This

Spring IoC (Inversion of Control) is a container that manages the full lifecycle of your application objects — creation, wiring, and destruction. Dependency Injection (DI) is the mechanism through which the container satisfies dependencies instead of your code using `new`. The `ApplicationContext` is the running instance of the IoC container.

---

## Where and Why to Use

| Situation | Use Spring IoC |
|---|---|
| You have services, repositories, clients — objects with dependencies | Yes |
| You want to swap implementations via config (test vs prod) | Yes |
| You need lifecycle management (`@PostConstruct`, `@PreDestroy`) | Yes |
| A simple CLI tool or a 3-class utility | No — manual `new` is simpler |
| AWS Lambda where startup cost matters and DI is overhead | No — prefer Dagger or manual wiring |

---

## Syntax at a Glance

| Annotation / Class | Purpose |
|---|---|
| `@Component` | Generic bean registration |
| `@Service` | Semantic alias for business logic |
| `@Repository` | Semantic alias for persistence; adds exception translation |
| `@Configuration` | Marks a class as a source of `@Bean` definitions |
| `@Bean` | Declares a method-level bean (for third-party types) |
| `@Autowired` | Injects a dependency (optional on single constructors) |
| `@Qualifier("name")` | Selects a specific bean when multiple match |
| `@Primary` | Marks a bean as the default when multiple match |
| `@Profile("env")` | Activates a bean only in the given profile |
| `@ConfigurationProperties(prefix)` | Binds a group of properties to a typed class |
| `@Lazy` | Defers bean creation to first use |
| `@PostConstruct` | Runs after all dependencies are injected |
| `@PreDestroy` | Runs before the bean is destroyed |
| `@Scope("prototype")` | Creates a new instance per injection |

---

## Code Examples

### A. Constructor injection (preferred)
```java
@Service
public class BillingService {

    private final PaymentClient paymentClient;
    private final AuditLogger auditLogger;

    public BillingService(PaymentClient paymentClient, AuditLogger auditLogger) {
        this.paymentClient = paymentClient;
        this.auditLogger = auditLogger;
    }

    public String charge(String orderId) {
        auditLogger.log("charging order " + orderId);
        return paymentClient.charge(orderId);
    }
}
```

### B. @Configuration + @Bean for third-party types
```java
@Configuration
public class ClientConfig {

    @Bean
    public PaymentClient paymentClient(PaymentProperties props) {
        return new HttpPaymentClient(props.getBaseUrl(), props.getApiKey());
    }
}
```

### C. Multiple implementations — disambiguation with @Qualifier
```java
public interface NotificationSender { void send(String message); }

@Component("emailSender") class EmailSender implements NotificationSender { ... }
@Component("smsSender")  class SmsSender  implements NotificationSender { ... }

@Service
class AlertService {
    private final NotificationSender sender;

    AlertService(@Qualifier("emailSender") NotificationSender sender) {
        this.sender = sender;
    }
}
```

### D. @ConfigurationProperties for typed config
```java
@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(String baseUrl, String apiKey, int timeoutMs) {}

// in application.yml:
// payment.base-url: https://payments.example
// payment.api-key: secret
// payment.timeout-ms: 3000
```

### E. @Profile to swap implementations
```java
@Service @Profile("!test")
public class RealEmailSender implements EmailSender { ... }

@Service @Profile("test")
public class FakeEmailSender implements EmailSender { ... }
```

---

## Problems It Solves

1. **Tight coupling** — without DI, `new PaymentClient()` buried in `OrderService` means you cannot swap implementations or mock in tests.
2. **Scattered configuration** — without `@ConfigurationProperties`, `@Value("${url}")` is repeated in 30 files; renaming a property breaks silently.
3. **Boilerplate lifecycle management** — without Spring, you write your own factories, registries, and shutdown hooks.
4. **Hard-to-test code** — constructor injection makes every class testable with `new MyService(mockDep)` − no container needed.
5. **Environment-specific wiring** — `@Profile` + `@ConfigurationProperties` eliminate `if/else` environment checks scattered through business logic.

---

## Methods and APIs

**ApplicationContext**
- `getBean(Class<T>)` — retrieve a bean by type
- `getBeansOfType(Class<T>)` — all beans implementing a type
- `publishEvent(ApplicationEvent)` — publish an event to all listeners

**ObjectProvider<T>**
- `getIfAvailable()` — returns the bean or null if absent (avoids `NoSuchBeanDefinitionException`)
- `stream()` — iterate all beans of a type

**@ConfigurationProperties** (via `@EnableConfigurationProperties` or `@SpringBootApplication`)
- Supports JSR-303 validation via `@Validated` on the properties class
- Hierarchical binding (nested objects, lists, maps)

---

## Best Practices

1. **Always use constructor injection** — fields cannot be `final` with field injection; constructor injection fails fast if a dep is missing.
2. **Group related properties with `@ConfigurationProperties`** — never scatter `@Value` for more than 1-2 single-use values.
3. **Keep `@Configuration` classes focused** — one config class per logical group (data, security, messaging).
4. **Prefer `@Primary` over `@Qualifier` at scale** — `@Primary` is declared on the bean; `@Qualifier` is declared at every injection point (brittle).
5. **Avoid `ApplicationContext.getBean()` in business logic** — it is service locator antipattern and breaks testability.

---

## Gotchas and Pitfalls

1. **Circular dependency with constructor injection** — Spring cannot resolve it. Refactor: extract shared logic to a third bean. Never "fix" it by switching to field injection.
2. **Prototype-in-singleton trap** — injecting a `@Scope("prototype")` bean into a singleton means you get the same prototype forever. Use `ObjectProvider<T>` or `ApplicationContext.getBean()`.
3. **`@Configuration` class not scanned** — if a config class is outside the `@SpringBootApplication` package, it is silently ignored. Use `@Import` or adjust scan paths.
4. **`@Transactional` on private methods** — Spring's AOP proxy cannot intercept private methods. The annotation is silently ignored.
5. **Overusing `@Lazy`** — deferred startup errors are harder to diagnose. Use only when startup time measurement proves a specific bean is slow.

---

## Recall Drills

1. Write a constructor-injected service from memory.
2. Explain when you would use `@Bean` over `@Component`.
3. Explain what happens when two beans implement the same interface.
4. Explain the prototype-in-singleton trap and how to fix it.
5. Explain the difference between `@Value` and `@ConfigurationProperties`.

---

## References

- Spring IoC Container: https://docs.spring.io/spring-framework/reference/core/beans.html
- Spring Bean Scopes: https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html
- Spring Boot Externalized Configuration: https://docs.spring.io/spring-boot/reference/features/external-config.html
