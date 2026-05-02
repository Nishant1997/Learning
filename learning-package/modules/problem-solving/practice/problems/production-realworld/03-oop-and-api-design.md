# Production & Real-World Problems: OOP and API Design

## Problem 1 (Hard): Refactor God Object

**Real Scenario:** Legacy monolith User class

```java
// 5000 lines, handles everything
public class User {
    // Profile
    String name, email, phone;
    
    // Authentication
    String password, salt;
    boolean twoFactorEnabled;
    void authenticate() { }
    
    // Billing
    String creditCard, billingAddress;
    void processBilling() { }
    
    // Notifications
    List<Notification> notifications;
    void sendEmail() { }
    
    // Analytics
    int loginCount, lastLoginTime;
    void trackAnalytics() { }
}
```

**Production Impact:**
- 100 test files with interdependencies
- Changes to password break billing logic
- Nobody understands the class
- 6-month bug backlog

**Refactor to:**
```
User (core identity)
├── UserProfile
├── UserAuthentication
├── UserBilling
├── UserNotifications
└── UserAnalytics
```

**Questions:**
1. How to decompose without breaking existing code?
2. Backward compatibility strategy?
3. Data consistency across classes?

---

## Problem 2 (Hard): Immutability at Scale

**Real Scenario:** High-concurrency payment system

Without immutability:
```java
public class Payment {
    String status;  // Initially NEW
    
    void process() {
        status = PROCESSING;
        if (validate()) {
            status = COMPLETED;  // Another thread saw COMPLETED but didn't validate
        }
    }
}

// Race condition: two threads update to inconsistent state
```

With immutability:
```java
public class Payment {
    private final String status;  // Never changes
    
    public Payment process() {
        return new Payment(PROCESSING);
    }
    
    public Payment complete() {
        return new Payment(COMPLETED);
    }
}
```

**Production Impact:**
- 10k concurrent payments, no race conditions
- Increased GC (more object creation)
- But correctness > performance

**Question:** When to sacrifice performance for immutability?

---

## Problem 3 (Medium): SOLID Violations Causing Cascading Failures

**Real Scenario:** Violation of Single Responsibility

```java
public class OrderProcessor {
    public void process(Order order) {
        // Calculate price (tax, discount)
        double price = calculatePrice(order);
        
        // Payment processing
        charge(order.card, price);
        
        // Send email
        smtp.send(order.email, "Order confirmed");
        
        // Update inventory
        inventory.decrement(order.items);
        
        // Log to analytics
        analytics.log(order);
    }
}

// One failure disrupts everything: email fails, inventory not updated
```

**Refactor with SRP:**
```
OrderProcessor
├── PricingService
├── PaymentService
├── EmailService
├── InventoryService
└── AnalyticsService
```

With orchestration:
```java
public void process(Order order) {
    // Each service handles failures independently
    Order withPrice = pricingService.calculate(order);
    withPrice = paymentService.charge(withPrice);
    
    // Async: failures don't cascade
    emailService.send(withPrice);
    inventoryService.update(withPrice);
}
```

---

## Problem 4 (Hard): API Backward Compatibility Nightmare

**Real Scenario:** Adding fields breaks old clients

```java
// v1
public class UserResponse {
    String name;
    String email;
}

// v2: Add new field
public class UserResponse {
    String name;
    String email;
    String role;  // Old client doesn't know about this
}

// Old client crashes: Unknown field 'role'
```

**Production Impact:**
- 30% of clients still on v1
- Sudden 50% error rate
- Customer support flooded
- Rollback in 10 minutes, loss of $50k

**Solutions:**
1. Ignore unknown fields in deserializer
2. Provide both v1 and v2 endpoints
3. Feature flags for gradual rollout

---

## Problem 5 (Hard): API Versioning at 100 Endpoints

**Real Scenario:** 100 REST endpoints, major version bump

Old clients still using v1, new clients on v2.

**Challenges:**
1. Maintain two code paths
2. Bug fixes: apply to both versions?
3. New feature: only in v2?
4. Documentation chaos

**Question:** Strategy to handle multi-version maintenance?

---

## Problem 6 (Medium): Inheritance Creating Fragile Codebase

**Real Scenario:** Deep inheritance hierarchy

```
Animal
└── Mammal
    └── Carnivore
        └── DomesticCat
            └── PersianCat
```

Problem: Adding method to Mammal breaks assumptions about what DomesticCat can do.

**Solution:** Composition with interfaces

```
DomesticCat
├── Animal  (composition)
├── Furry   (interface)
└── Predator (interface)
```

**Question:** When to refactor from inheritance to composition?

---

## Solutions Checklist

- [ ] Object responsibilities clearly separated
- [ ] No circular dependencies
- [ ] API changes don't break old clients
- [ ] Immutability justified by concurrency needs
- [ ] Decomposition doesn't sacrifice cohesion
