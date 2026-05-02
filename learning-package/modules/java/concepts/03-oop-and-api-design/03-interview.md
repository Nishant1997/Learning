# OOP and API Design — Interview Questions

---

## Level 1: Junior (0–2 years)

**Q1. What are the four pillars of OOP?**
> Encapsulation (hide state, expose behavior), Abstraction (hide implementation), Inheritance (extend behavior), Polymorphism (runtime behavior dispatch). Be ready to give a one-sentence example for each.

**Q2. What is encapsulation and why does it matter?**
> Bundling data and methods that operate on that data into a class, and restricting direct access to the data. It matters because it protects invariants — callers can't bypass business rules like "balance can't go negative."

**Q3. When would you use an interface vs an abstract class?**
> Interface: defines a contract with no shared state. Abstract class: shares implementation across subclasses. Prefer interfaces for behavioral contracts; use abstract classes when subclasses need shared fields or constructors.

**Q4. What does the `@Override` annotation do?**
> It tells the compiler this method is overriding a parent method. It generates a compile error if the signature doesn't match any parent method — prevents silent typos like `equals(MyType o)` instead of `equals(Object o)`.

**Q5. What is a constructor, and why might you use a static factory method instead?**
> Constructor creates an instance. Static factory has: a descriptive name, can return a subtype, can cache instances, and can be used in interfaces. E.g., `List.of()` vs `new ArrayList<>()`.

---

## Level 2: Mid-Level (2–5 years)

**Q1. Explain composition over inheritance with a real example.**
> Inheritance is correct only for "is-a" relationships with contract honoring. Composition is better when behaviors vary independently. E.g., a `Report` with `Logger` and `Formatter` via composition can swap implementations. If `Report extends FormattedReport`, changing formatting breaks all subclasses.

**Q2. What is the Liskov Substitution Principle and describe a violation.**
> Subtypes must be substitutable for their parent without changing program correctness. Classic violation: `Square extends Rectangle` — setting width changes height, breaking callers that resize width and expect height unchanged.

**Q3. Given a class with 8 constructor parameters, how would you refactor it?**
> Use a builder pattern for optional parameters, or split the class (too many params often means too many responsibilities). Alternatively group related params into value objects: `Address(street, city, zip)` instead of three separate strings.

**Q4. What is the Open/Closed Principle and how do you apply it?**
> Software should be open for extension, closed for modification. In practice: instead of `if type == "X"` in a method, add a new class per type that implements an interface. New behavior added without editing existing tested code.

**Q5. How does Dependency Inversion Principle improve testability?**
> When high-level classes depend on abstractions (interfaces), you can inject a test double (mock, stub) in tests without needing real infrastructure. Without DIP, you need the real database/network to test any class that uses `new ConcreteRepo()`.

---

## Level 3: Senior (5–8 years)

**Q1. You're reviewing a service that constructs a database connection inside its business logic. What's wrong and how do you fix it?**
> Violates DIP — the class controls its own dependency, making it impossible to test without a real database. Fix: inject the connection/repository via constructor. Now tests pass a fake. Production wires the real one. The class doesn't know or care which.

**Q2. A team has a utility class with 50 static methods shared across the codebase. Describe the architectural risk.**
> Utility classes with static methods introduce tight coupling to the specific implementation, cannot be mocked in tests, cannot be subclassed for specialization, and become a God class. Refactor by extracting cohesive behavior into services with interfaces, injected via DI container.

**Q3. How do you design a value object vs an entity in a payment system?**
> `Money(amount, currency)` is a value object — immutable, no identity, equality by content. Two `Money(100, USD)` are equal. `Payment(id, ...)` is an entity — has unique identity, mutable status lifecycle. Two payments with identical data are still different payments if they have different IDs.

---

## Level 4: Staff / Principal (8+ years)

**Q1. Your team is building a plugin system where third parties add behaviors. How does OOP design enable this safely?**
> Define stable abstract plugin interfaces (contracts) that third parties implement. Use a plugin registry for discovery. Core system depends only on the interface, not concrete plugins. This is the Open/Closed Principle at architectural scale — core never changes when new plugins arrive. Add interface versioning (v1, v2 contracts) to handle evolution.

**Q2. Review this anti-pattern and describe the systemic damage it causes over time:**
```java
class OrderService extends BaseService {
    @Override protected void audit(String op) { ... }  // customizes audit behavior
}
```
> `OrderService` inherits behavior it may not fully understand. When `BaseService.audit()` changes semantics, `OrderService` silently inherits the change. Over time: subclasses with overrides that partially apply, test coverage gaps because tests assume parent behavior, and refactoring base class breaks all subclasses. The systemic fix is composition: inject an `AuditStrategy` instead of inheriting it.

---

## Level 5: Distinguished Engineer

**Q1. OOP has been criticized for years. What problems does it fundamentally fail to solve, and what paradigms address them?**
> OOP couples data and behavior, making cross-cutting concerns (logging, tracing, transactions) invasive — leading to AOP or decorator patterns. Mutable shared state in OOP causes concurrency bugs that functional paradigms (immutable values, pure functions) prevent by construction. Inheritance creates rigid type hierarchies — type classes (Haskell, Rust traits) provide structural polymorphism without hierarchy. Practical Java engineers use OOP for structure and borrow FP principles (immutability, lambdas, streams) for data transformation, getting the best of both.
