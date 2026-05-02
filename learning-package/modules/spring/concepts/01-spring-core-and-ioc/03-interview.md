# Spring Core and IoC — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: basic DI concepts, annotation knowledge, bean lifecycle awareness.*

**Q1. What is dependency injection and why does it exist?**
> Dependency injection is a pattern where an object receives its dependencies from an external source instead of creating them itself. It exists to decouple classes — `OrderService` should not `new` a `PaymentClient` because that hard-wires a specific implementation. With DI, you can swap an implementation via configuration, mock it in tests, and manage lifecycle centrally.

**Q2. What do `@Component`, `@Service`, and `@Repository` do?**
> All three are stereotypes that mark a class as a Spring-managed bean. Spring scanning picks them up and registers them in the `ApplicationContext`. The differences are semantic: `@Service` indicates business logic, `@Repository` adds exception translation for persistence errors, `@Component` is the generic form. Choose the one that best describes the class's role.

**Q3. Where should `@Autowired` go — field, constructor, or setter?**
> Prefer constructor injection. It makes dependencies explicit in the class signature, allows fields to be `final`, and works in unit tests without a Spring container. Avoid field injection — it cannot be used with `final` fields and produces NPEs when you call `new MyClass()` in a test.

**Q4. What is bean scope and what is the default?**
> Scope controls how many instances Spring creates. The default is `singleton` — one shared instance per `ApplicationContext`. Other scopes include `prototype` (new instance per injection), `request`, and `session` (for web apps).

**Q5. What is the difference between `@Configuration` + `@Bean` and `@Component`?**
> `@Component` lets Spring create the bean via its default constructor or classpath scanning. `@Configuration` + `@Bean` gives you explicit control over construction — you write a factory method, choose constructor arguments, and call setup code. Use `@Bean` for third-party classes you do not own or when construction is complex.

---

## Level 2: Mid-Level (2–5 years)
*Tests: wiring tradeoffs, scopes, profiles, typed configuration.*

**Q1. Why is constructor injection preferred over field injection in production code?**
> Field injection relies on reflection after object creation — fields are `null` until Spring injects them, so `new MyService()` in a test gives NPEs. Constructor injection makes dependencies visible in the signature, supports `final` fields for immutability, and works in pure unit tests without a container.

**Q2. Two beans implement the same interface. How does Spring decide which to inject, and how do you control it?**
> Spring throws `NoUniqueBeanDefinitionException` unless you disambiguate. Use `@Primary` to mark a preferred default, or `@Qualifier("beanName")` at the injection point to select a specific bean. To inject all implementations, declare `List<Interface>` or `Map<String, Interface>`.

**Q3. What is `@ConfigurationProperties` and how does it differ from `@Value`?**
> `@Value("${key}")` injects a single property inline — it scatters configuration across the codebase. `@ConfigurationProperties(prefix = "payment")` binds a whole property group to a typed record/class, supports JSR-303 validation at startup, and is refactoring-safe. Prefer it for any group of related settings.

**Q4. What is `@Profile` and when do you use it?**
> `@Profile("staging")` activates a bean only when that profile is active. Use it to swap implementations between environments — a real payment gateway in production and a test stub locally — without `if/else` in application logic.

**Q5. What is the difference between `singleton` and `prototype` scope? What is the injection pitfall?**
> `singleton` creates one shared instance. `prototype` creates a new instance each time it is requested. The pitfall: injecting a `prototype` into a `singleton` freezes one prototype instance; the singleton never gets a fresh one. Fix it with `Provider<T>` lookup or `ApplicationContext.getBean()`.

---

## Level 3: Senior (5–8 years)
*Tests: startup diagnosis, circular dependency resolution, auto-configuration internals.*

**Q1. Your Spring Boot app has 200+ beans and takes 8 seconds to start. How do you diagnose and reduce startup time?**
> Enable `spring.main.lazy-initialization=true` and measure the difference. Use Actuator `/actuator/startup` to see per-bean contribution. Common culprits: Hibernate schema validation, Flyway migration, heavyweight `@PostConstruct` calls. Fix: mark non-critical beans `@Lazy`, move expensive init to `@EventListener(ApplicationReadyEvent.class)`, and pre-warm caches asynchronously.

**Q2. How does Spring handle circular dependencies? When does it work and when does it fail?**
> Spring resolves circular singleton-bean dependencies via a three-level cache — it exposes a partial bean reference before full initialisation. This works for setter/field injection only. Constructor injection has no partially-constructed object to expose, so circular constructor dependencies always fail with `BeanCurrentlyInCreationException`. Safe fix: extract shared logic into a third bean, or reassign ownership.

**Q3. Walk through what Spring Boot auto-configuration does when your app starts.**
> Boot reads all registered `AutoConfiguration` classes. Each carries `@ConditionalOnClass`, `@ConditionalOnMissingBean`, etc. — it activates only when conditions pass. Your own `@Bean` definitions trigger `@ConditionalOnMissingBean`, suppressing the auto-configured version. Run with `--debug` to print the full conditions evaluation report.

**Q4. Your app fails with "No qualifying bean of type X found". Walk through your diagnosis.**
> Step 1: Is the class annotated or declared via `@Bean`? Step 2: Is its package under the scan root? Step 3: Does a `@ConditionalOn*` block its creation? Step 4: Profile mismatch? Run `--debug` to see the conditions report or query `/actuator/beans`.

**Q5. What is `ApplicationContext` versus `BeanFactory`?**
> `BeanFactory` is the basic lazy container. `ApplicationContext` extends it with eager singleton creation at startup, event publishing, AOP integration, `MessageSource` for i18n, and full environment abstraction. In production Spring Boot apps you always use `ApplicationContext`.

---

## Level 4: Staff / Principal (8+ years)
*Tests: architectural migration planning, multi-context design, plugin patterns.*

**Q1. Your team uses field injection across 150 service classes. Make the case to change this and define the migration plan.**
> Field injection hides the dependency graph, produces NPEs in unit tests, and prevents `final` fields. Migration plan: (1) add a lint rule (Checkstyle/ArchUnit) to reject new field injection; (2) use IDE bulk-refactor per class; (3) fix circular deps as they surface — each is a design problem worth solving; (4) track progress per module. Do it incrementally over sprints, not in one Big Bang PR.

**Q2. Your app has a parent context and two child contexts (web and batch). Explain visibility and a classic mistake.**
> Parent beans are visible to all children. Child beans are invisible to the parent and sibling children. Classic mistake: defining a `@Transactional` domain service in the web child — the batch child gets a separate proxy with a separate transaction manager. Shared domain services belong in the parent context.

**Q3. Design a plugin system using Spring where modules self-register without modifying core code.**
> Each plugin module declares a `@Bean` of type `PluginDescriptor`. Core injects `List<PluginDescriptor>` — Spring assembles it automatically. Use `@Order` for sequencing. For post-startup registration, implement `ApplicationListener<ContextRefreshedEvent>`. For fully dynamic runtime plugins, use Spring Cloud's child context or PF4J.

---

## Level 5: Distinguished Engineer
*Tests: first-principles, DI framework comparisons, knowing when not to use Spring.*

**Q1. In what scenarios would you NOT use Spring IoC and wire dependencies manually? Defend the position.**
> Spring IoC adds startup cost, CGLib/JDK proxy overhead, and classpath-scanning complexity. For CLI tools and lambdas where startup time and binary size matter, manual wiring or Dagger (compile-time code generation) wins. For a three-class microfunction, `new` in `main()` is clearer and faster. Use a container when wiring complexity exceeds what you can manage explicitly — DI is a tool, not a reflex.

**Q2. Compare Spring IoC, Guice, Dagger, and Quarkus CDI at architecture level. What does each optimise for?**
> Spring: runtime reflection, maximum ecosystem breadth, multi-second startup — optimises for developer productivity. Guice: runtime, lighter, explicit module declarations, common in Google-internal services. Dagger: compile-time code generation, zero reflection overhead — critical for Android startup. Quarkus CDI: build-time bootstrap and AOT compilation — millisecond startup for serverless, but less dynamic. The trend: compile-time DI wins for serverless; runtime DI wins when ecosystem depth and dynamic wiring justify the cost.
