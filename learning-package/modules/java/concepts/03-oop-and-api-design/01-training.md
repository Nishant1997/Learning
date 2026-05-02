# OOP and API Design — Training

## Why This Matters

Interviewers evaluate not just whether code works, but whether the design survives requirement changes without rewrites. Good OOP design leads to code that's readable, testable, and extensible. Bad OOP design leads to "just add another if statement" codebases that grow increasingly fragile.

---

## The Four OOP Pillars (Practical Interpretation)

### Encapsulation — Hide State, Expose Safe Operations

Objects protect their own invariants. Callers interact through an API that can enforce rules.

```java
// Bad: exposes mutable state, caller can break invariant
public class BankAccount {
    public double balance;   // anyone can set this to -1M
}

// Good: balance is protected by business rules
public class BankAccount {
    private double balance;
    private final String id;

    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        balance += amount;
    }

    public void withdraw(double amount) {
        if (amount > balance) throw new InsufficientFundsException("Balance: " + balance);
        balance -= amount;
    }

    public double getBalance() { return balance; }
}
```

**Rule:** If a field can be written to from outside the class, your class doesn't control its own invariants.

---

### Abstraction — Expose Behavior, Hide Implementation

Callers should interact with the *what*, not the *how*.

```java
// Caller shouldn't care how messages are delivered
public interface MessageSender {
    void send(String recipient, String body);
}

class EmailSender implements MessageSender { ... }
class SmsSender implements MessageSender { ... }
class SlackSender implements MessageSender { ... }

// Service depends on abstraction, not concrete type
public class NotificationService {
    private final MessageSender sender;

    public NotificationService(MessageSender sender) {
        this.sender = sender;
    }

    public void notifyUser(User user, String message) {
        sender.send(user.getContactInfo(), message);
    }
}
```

You can now swap delivery mechanisms without touching `NotificationService`.

---

### Inheritance vs Composition — Know When Each Applies

**Inheritance** is appropriate for **true is-a relationships** where the subtype genuinely extends the parent's contract.

```java
// Valid: Circle IS-A Shape. It extends Shape's area() contract.
abstract class Shape { abstract double area(); }
class Circle extends Shape {
    private double radius;
    @Override double area() { return Math.PI * radius * radius; }
}
```

**Composition over inheritance** when behavior varies independently, or you need runtime flexibility.

```java
// Problem: logging and retry are orthogonal concerns — don't couple them in inheritance
class ServiceImpl extends BaseServiceWithLogging {  // brittle!
    // Now ServiceImpl can't extend anything else in Java's single-inheritance model
}

// Better: inject behaviors
class Service {
    private final Logger logger;
    private final RetryPolicy retryPolicy;

    Service(Logger logger, RetryPolicy retryPolicy) {
        this.logger = logger;
        this.retryPolicy = retryPolicy;
    }

    public Response call(Request req) {
        logger.info("Calling with {}", req);
        return retryPolicy.execute(() -> doCall(req));
    }
}
```

**Guideline:** Prefer composition. Use inheritance only when the subtype **is genuinely a specialization** of the supertype and can fully substitute for it.

---

### Polymorphism — Replace Conditions With Behavior Dispatch

```java
// Bad: growing if-else that you'll add to every time a new payment type appears
public BigDecimal calculateFee(Payment payment) {
    if (payment.getType().equals("WIRE")) {
        return BigDecimal.valueOf(25);
    } else if (payment.getType().equals("ACH")) {
        return BigDecimal.valueOf(2.50);
    } else if (payment.getType().equals("CARD")) {
        return payment.getAmount().multiply(BigDecimal.valueOf(0.029));
    }
    throw new IllegalArgumentException("Unknown type");
}

// Good: each type knows its own fee logic
interface Payment {
    BigDecimal calculateFee();
}

record WirePayment(BigDecimal amount) implements Payment {
    public BigDecimal calculateFee() { return BigDecimal.valueOf(25); }
}
record AchPayment(BigDecimal amount) implements Payment {
    public BigDecimal calculateFee() { return BigDecimal.valueOf(2.50); }
}
record CardPayment(BigDecimal amount) implements Payment {
    public BigDecimal calculateFee() { return amount.multiply(BigDecimal.valueOf(0.029)); }
}
```

Adding a new payment type now requires a new class, not editing existing code.

---

## SOLID Principles

| Principle | One-Line Rule | Violation Sign |
|---|---|---|
| Single Responsibility | One reason to change | Class name includes AND (UserManagerAndLogger) |
| Open/Closed | Extend behavior without modifying core | Adding a feature requires editing stable class |
| Liskov Substitution | Subtype usable wherever supertype is expected | Override throws exceptions parent doesn't |
| Interface Segregation | Small, focused interfaces | Implementing interface requires dummy methods |
| Dependency Inversion | Depend on abstractions | `new ConcreteService()` inside business logic |

### SRP Example

```java
// Violation: one class does parsing, validation, and persistence
class OrderProcessor {
    public void process(String json) {
        Order order = parseJson(json);      // parsing — reason 1 to change
        validateOrder(order);               // validation rules — reason 2
        database.save(order);               // persistence layer — reason 3
        emailService.notifyCustomer(order); // notification — reason 4
    }
}

// Better: each class has one responsibility
class OrderParser    { Order parse(String json) {...} }
class OrderValidator { void validate(Order order) {...} }
class OrderRepository{ void save(Order order) {...} }
class OrderNotifier  { void notify(Order order) {...} }
```

---

## Domain Modeling

| Concept | Definition | Example |
|---|---|---|
| Entity | Has unique identity + lifecycle | `Order`, `User`, `Account` |
| Value Object | Immutable, equality by value | `Money`, `Address`, `Email` |
| Service | Orchestrates domain operations | `OrderService`, `PaymentService` |
| Repository | Data access abstraction | `OrderRepository` |

```java
// Value object: immutable, equals by content
public record Money(BigDecimal amount, Currency currency) {
    public Money add(Money other) {
        if (!currency.equals(other.currency)) throw new MismatchedCurrencyException();
        return new Money(amount.add(other.amount), currency);
    }
}

// Entity: has identity, mutable lifecycle
public class Order {
    private final OrderId id;    // identity
    private OrderStatus status;  // mutable lifecycle state

    public void confirm() {
        if (status != OrderStatus.PENDING) throw new InvalidStateException();
        status = OrderStatus.CONFIRMED;
    }
}
```

---

## API Design Principles

1. **Make illegal states unrepresentable** — use types to eliminate impossible combinations
2. **Fail at construction, not at use** — validate in constructor, not scattered in methods
3. **Return immutable views** — don't let callers mutate your internals
4. **Name by intent** — `getUserById(id)` not `get(id)` not `fetch(id, "user")`

```java
// Hard to misuse
public class EmailAddress {
    private final String value;

    public EmailAddress(String raw) {
        if (raw == null || !raw.contains("@")) {
            throw new IllegalArgumentException("Invalid email: " + raw);
        }
        this.value = raw.toLowerCase().trim();
    }

    public String getValue() { return value; }
}
// Now you can never have an invalid EmailAddress in scope
```

---

## Learn More
- [Composition over Inheritance — Baeldung](https://www.baeldung.com/java-composition-aggregation-association)
- [SOLID Principles in Java — Baeldung](https://www.baeldung.com/solid-principles)
- [Domain-Driven Design Concepts — Martin Fowler](https://martinfowler.com/tags/domain%20driven%20design.html)
- [Effective Java — Item 16: Favor composition over inheritance](https://www.oreilly.com/library/view/effective-java-3rd/9780134686097/)
