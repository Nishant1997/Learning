# Spring Core and IoC — Practice Problems

## Problem 1: Constructor Injection Refactor

### Problem Statement
You inherited a module where 12 services use field injection (`@Autowired private X x;`). Refactor one feature slice (3 services) to constructor injection without changing behavior.

### Expected Approach Hint
- Replace field injection with constructor parameters.
- Mark dependencies `final`.
- Fix tests that relied on reflection-based injection.

### Acceptance Criteria
- No field injection in the chosen slice.
- All unit tests pass without Spring context startup.
- No runtime behavior changes.

---

## Problem 2: Multi-Bean Ambiguity

### Problem Statement
You have three implementations of `NotificationSender`: email, SMS, and push. `AlertService` fails startup with `NoUniqueBeanDefinitionException`.

### Expected Approach Hint
- Use `@Primary` for default behavior.
- Use `@Qualifier` where non-default behavior is needed.

### Acceptance Criteria
- App starts cleanly.
- `AlertService` uses the default sender.
- A second service explicitly uses a non-default sender.

---

## Problem 3: Typed Configuration Migration

### Problem Statement
A codebase has 20 scattered `@Value` entries for one external payment integration. Consolidate to typed properties.

### Expected Approach Hint
- Create a `@ConfigurationProperties(prefix = "payment")` record/class.
- Add validation annotations.
- Wire into a config class via `@Bean`.

### Acceptance Criteria
- No scattered `@Value` references for payment config.
- Invalid config fails startup with clear message.
- One integration test verifies properties binding.

---

## Problem 4: Circular Dependency Diagnosis

### Problem Statement
`OrderService` depends on `InvoiceService`, and `InvoiceService` depends on `OrderService`, causing `BeanCurrentlyInCreationException`.

### Expected Approach Hint
- Draw dependency graph.
- Extract shared logic into a third service.

### Acceptance Criteria
- Circular dependency removed.
- Constructor injection kept in both services.
- Existing behavior preserved through tests.

---

## Problem 5: Startup Time Reduction

### Problem Statement
Spring Boot startup time is 12 seconds. Reduce startup to under 6 seconds without removing required features.

### Expected Approach Hint
- Use `/actuator/startup` and identify heavy beans.
- Move heavy init to `ApplicationReadyEvent` where safe.
- Limit component scan scope.

### Acceptance Criteria
- Startup time reduced by at least 40%.
- No startup regressions in health checks.
- Document top 3 startup bottlenecks and fixes.
