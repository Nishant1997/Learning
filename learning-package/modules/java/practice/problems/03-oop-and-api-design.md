# Problems: OOP and API Design

## Problem 1 (Medium): Service God Class Refactoring

**Type:** Production Refactoring + Design

**Problem Statement:**
You inherit a 3,000-line `UserService` that does everything. Decompose it:

```java
public class UserService {
    public void createUser(UserRequest req) { /* 200 lines */ }
    public void updateUser(User user) { /* 150 lines */ }
    public void sendWelcomeEmail(User user) { /* 80 lines */ }
    public void assignDefaultPermissions(User user) { /* 100 lines */ }
    public void createUserAuditLog(User user, String action) { /* 40 lines */ }
    public void syncToLDAP(User user) { /* 120 lines */ }
    public void notifySlack(User user, String msg) { /* 30 lines */ }
    // ... 50 more methods
}
```

**Requirements:**
1. Identify the domains (email, permissions, audit, directory, notifications)
2. Design clean service boundaries
3. Show the extracted classes
4. Define clear contracts between services
5. Explain how you'd test each independently

**Real Scenario:**
Different teams own different pieces (auth owns permissions, security owns audit, ops owns notifications). God classes prevent parallelization.

**Hints:**
- Look for cohesion failures: email + auth shouldn't be together
- Think about which services can be tested in isolation
- Consider dependency flow (some services depend on others)

---

## Problem 2 (Hard): Design Immutable Domain Object

**Type:** System Design Interview

**Problem Statement:**
Design an immutable `Order` class for an e-commerce system:

```java
// REQUIREMENTS:
// 1. Immutable (thread-safe by design)
// 2. Supports complex nested objects (customer, LineItems, Shipment)
// 3. Defensive copy on construction
// 4. Proper equals/hashCode/toString
// 5. Optional fields handled safely
// 6. Serializable for storage
```

**Starting Point:**
```java
public class Order {
    private final String orderId;
    private final Customer customer;
    private final List<LineItem> items;
    private final Shipment shipment;
    private final LocalDateTime createdAt;
}
```

**Questions:**
1. How do you prevent mutations of `items` list returned to caller?
2. How do you handle null optional fields?
3. What does proper defensive copy look like?
4. How do equals/hashCode work with nested objects?

**Production Context:**
Orders flow through multiple microservices. Immutability prevents accidental corruption when passed between services.

---

## Problem 3 (Medium): SOLID Principles Violation Hunt

**Type:** Code Review + Interview

**Problem Statement:**
Identify which SOLID principle(s) each code snippet violates:

**Snippet 1 (SRP violation):**
```java
public class PaymentProcessor {
    public void validateCard(Card card) { /* 20 lines */ }
    public void chargeCard(Card card, BigDecimal amount) { /* 50 lines */ }
    public void persistPayment(Payment p, Database db) { /* 30 lines */ }
    public void sendEmail(String email, String receipt) { /* 25 lines */ }  // ← Why wrong?
}
```

**Snippet 2 (LSP violation):**
```java
class Rectangle {
    public void setWidth(int w) { this.width = w; }
    public void setHeight(int h) { this.height = h; }
    public int area() { return width * height; }
}

class Square extends Rectangle {
    @Override
    public void setWidth(int w) { this.width = w; this.height = w; }  // ← Why wrong?
}
```

**Snippet 3 (ISP violation):**
```java
interface DataStore {
    void save(Object o);
    void load(String id);
    void query(String sql);
    void delete(String id);
    void backup();
    void restore();
}

class InMemoryCache implements DataStore { /* forced to implement all */ }
class FileSystem implements DataStore { /* forced to implement backup/restore */ }
```

**Your Task:**
1. Identify the violation
2. Explain business impact
3. Refactor to follow SOLID

---

## Problem 4 (Hard): Domain-Driven Design at Scale

**Type:** System Design

**Problem Statement:**
Model a payment domain (NOT a relational database).

Requirements:
- `Payment` entity: has identity, state transitions, business rules
- `Money` value object: immutable, currency-aware, arithmetic operations
- `PaymentGateway` service: boundary to external service
- Invariants: amount > 0, currency consistency, idempotency

Design:
1. Entity vs Value Object classification
2. State machine for Payment lifecycle
3. Domain events (PaymentCreated, PaymentProcessed, PaymentFailed)
4. How to enforce invariants
5. Repository abstraction

**Real Production Use:**
Payment service processes 10K/sec with 50+ microservices. Clear domain boundaries prevent cascading failures and simplify testing.

---

## Problem 5 (Medium): Inheritance vs Composition Decision

**Type:** Interview Design Question

**Problem Statement:**
Given:
```java
class Logger {
    public void log(String msg) { /* ... */ }
}

class DatabaseLogger extends Logger {
    // persists logs to database
}

class FileLogger extends Logger {
    // persists logs to file
}
```

Questions:
1. Pros and cons of this design?
2. What if you want a `DatabaseAndFileLogger`?
3. Redesign using composition

**Better Design:**
```java
// Composition
class Logger {
    private List<LogAppender> appenders;
    public void log(String msg) {
        for (LogAppender a : appenders) a.append(msg);
    }
}
```

**When to use each:**
- Inheritance: "is-a" relationship, stable interface, single clear hierarchy
- Composition: flexibility, multiple behaviors, avoiding diamond problem

---

## Problem 6 (Medium): API Design for Extensibility

**Type:** Interview

**Problem Statement:**
Design a public API for a payment library that:
- Processes payments
- Supports multiple gateways (Stripe, PayPal, Square)
- Extensible for future gateways
- Easy to test with fakes

```java
// Good design should allow:
PaymentGateway stripe = new StripeGateway(apiKey);
PaymentResult result = stripe.charge(order);

// And testing:
PaymentGateway fake = new FakeGateway();  // always succeeds
```

**Requirements:**
1. Clean interface
2. Error handling strategy
3. Async vs sync
4. Extension points clear

---

## Solutions Checklist

- [ ] SOLID principles referenced with examples
- [ ] Design decisions justified
- [ ] Tradeoffs discussed (simplicity vs flexibility)
- [ ] Testing strategy clear
- [ ] Production deployment concerns addressed
