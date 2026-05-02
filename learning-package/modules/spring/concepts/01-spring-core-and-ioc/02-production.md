# Spring Core and IoC — Production Issues

---

## Issue Type 1: Slow Application Startup

**Symptoms:** App takes 8–30 seconds to start. Kubernetes liveness probe fails before startup completes. Deployments time out.

**How to Identify:**
- Enable `--debug` flag: Spring prints a startup report with bean counts and conditions.
- Add `spring-boot-actuator` and hit `/actuator/startup` — it lists per-bean startup times.
- Add `@PostConstruct` timing logs to suspect classes.

**Debug Steps:**
1. Count total beans: `/actuator/beans` — over 400 beans in a simple app signals over-scanning.
2. Check Flyway or Hibernate: `spring.jpa.hibernate.ddl-auto=validate` triggers schema validation at startup.
3. Identify heavy `@PostConstruct` methods: anything doing network calls, schema checks, or large data loads.
4. Check component scan root: a root package that's too broad scans third-party JARs.

**Fix / Mitigation:**
```yaml
# Defer non-critical beans
spring:
  main:
    lazy-initialization: true

# Listen after all beans ready — don't block startup
```
```java
@Component
public class DataPreloader {
    @EventListener(ApplicationReadyEvent.class)
    public void preload() {
        // runs after startup is complete, not blocking it
        cache.warmUp();
    }
}
```

---

## Issue Type 2: NoSuchBeanDefinitionException / NoUniqueBeanDefinitionException

**Symptoms:** App fails to start with `No qualifying bean of type 'X' found` or `expected single matching bean but found 2`.

**How to Identify:**
- Read the full exception — it names the injection point (field/constructor/method) and the target type.
- Run `--debug` and search for the class name in the conditions evaluation report.
- Check `/actuator/beans` in a working environment and compare to the failing one.

**Debug Steps:**
1. `NoSuchBeanDefinitionException`: Is the class annotated (`@Service`, `@Component`, etc.)? Is it in the component scan path?
2. Is a `@ConditionalOnProperty` or `@ConditionalOnClass` blocking it?
3. Is the `@Profile` mismatched? Run with the expected profile active.
4. `NoUniqueBeanDefinitionException`: Multiple beans implement the same interface — add `@Primary` or `@Qualifier`.

**Fix / Mitigation:**
```java
// Option 1: mark a default
@Primary
@Service
public class DefaultPaymentClient implements PaymentClient { ... }

// Option 2: qualify at the injection point
@Service
public class CheckoutService {
    CheckoutService(@Qualifier("stripeClient") PaymentClient paymentClient) {
        this.paymentClient = paymentClient;
    }
}

// Option 3: inject all implementations
@Service
public class PaymentRouter {
    private final Map<String, PaymentClient> clients;
    PaymentRouter(Map<String, PaymentClient> clients) { this.clients = clients; }
}
```

---

## Issue Type 3: Circular Dependency Failure

**Symptoms:** `BeanCurrentlyInCreationException: Error creating bean 'A': Requested bean is currently in creation`.

**How to Identify:**
- The exception stack trace names both beans in the cycle.
- This only occurs with constructor injection (which is correct — it surfaces a real design problem).

**Debug Steps:**
1. Draw the dependency graph: A → B → C → A is the circular chain.
2. Decide: Does this cycle represent a legitimate relationship or an abstraction violation?
3. Extract shared logic into a third `@Service` that neither A nor B depends on circularly.

**Fix / Mitigation:**
```java
// BAD: A depends on B, B depends on A
@Service class ServiceA { ServiceA(ServiceB b) { ... } }
@Service class ServiceB { ServiceB(ServiceA a) { ... } }

// GOOD: Extract shared logic to a third bean
@Service class SharedLogic { ... }
@Service class ServiceA { ServiceA(SharedLogic s) { ... } }
@Service class ServiceB { ServiceB(SharedLogic s) { ... } }

// NEVER "fix" by switching to field injection — that only hides the problem
```

---

## Issue Type 4: Configuration Properties Not Bound / Wrong Value

**Symptoms:** A `@ConfigurationProperties` class has null fields. `@Value("${key}")` throws `IllegalArgumentException: Could not resolve placeholder`. A property behaves differently between environments.

**How to Identify:**
- Hit `/actuator/env` — it shows the resolved value for each property key and which source wins (application.yml, environment variable, system property).
- Check for typos in the property prefix or key name.
- Check property source order: environment variables override `application.yml` overrides `application-default.yml`.

**Debug Steps:**
1. `/actuator/env/payment.base-url` — shows the source and value.
2. Check binding: `spring.config.import` might be missing a secrets file in production.
3. Check naming: `payment.baseUrl` in YAML binds to `baseUrl` field; kebab-case `payment.base-url` also binds correctly via relaxed binding.

**Fix / Mitigation:**
```java
@ConfigurationProperties(prefix = "payment")
@Validated  // triggers startup failure if constraints not met
public record PaymentProperties(
    @NotBlank String baseUrl,
    @Positive int timeoutMs
) {}

// Add @EnableConfigurationProperties if auto-detection is off
@Configuration
@EnableConfigurationProperties(PaymentProperties.class)
public class PaymentConfig { ... }
```

---

## Issue Type 5: @Transactional / Proxy Bypass (AOP Issues)

**Symptoms:** `@Transactional` method does not roll back. A security `@PreAuthorize` annotation is silently ignored. An `@Async` method runs synchronously.

**How to Identify:**
- Add a breakpoint or log at the start of the method — check if the Spring proxy is intercepting (it should be of type `$$SpringCGLIB$$...`).
- Check if the method is `private` or `final`.
- Check if the call is `this.method()` from within the same bean.

**Debug Steps:**
1. Is the method `public`? AOP proxies only intercept `public` methods.
2. Is the call `this.transactionalMethod()` from within the same class? This bypasses the proxy.
3. Is the class `final`? CGLIB cannot proxy final classes.
4. Is `@EnableTransactionManagement` or `@EnableMethodSecurity` present?

**Fix / Mitigation:**
```java
// BAD: self-invocation bypasses proxy
@Service
public class OrderService {
    public void process(Order order) {
        this.save(order);  // proxy NOT called
    }
    @Transactional
    public void save(Order order) { ... }
}

// GOOD: inject self or extract to a separate bean
@Service
public class OrderService {
    private final OrderPersistenceService persistenceService;

    public void process(Order order) {
        persistenceService.save(order);  // separate bean — proxy IS called
    }
}
```
