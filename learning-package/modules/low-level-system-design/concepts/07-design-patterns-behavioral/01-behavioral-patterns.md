# Behavioral Patterns

## 1. What It Is and Why It Matters

Behavioral patterns define interaction flows and communication protocols between objects.

Core patterns:
- Strategy
- Observer
- Command
- State
- Chain of Responsibility
- Template Method

## 2. How It Works

Pattern fit examples:
- Strategy for interchangeable algorithms.
- State for behavior changes by lifecycle stage.
- Command for queuing, undo, and auditability.

## 3. Common Approaches

- Strategy via injected interfaces in DI containers.
- Observer for event-driven updates with loose coupling.
- State pattern for complex status transitions.

## 4. Build From Scratch (Java Sketch)

```java
public interface PricingStrategy {
    Money price(Cart cart);
}

public final class PeakHourPricing implements PricingStrategy {
    public Money price(Cart cart) { return cart.subtotal().multiply(new BigDecimal("1.20")); }
}

public final class StandardPricing implements PricingStrategy {
    public Money price(Cart cart) { return cart.subtotal(); }
}
```

## 5. Edge Cases and Failure Modes

- Strategy selection logic duplicated across codebase.
- Observer callbacks causing implicit side effects and order bugs.
- State transitions without guard checks.

## 6. Interview Tradeoff Q and A

Q: State pattern vs if-else switch?
A: State pattern scales better for many transitions and enforces transition-specific behavior.

## 7. When Not To Use

- Avoid introducing command/event patterns for very small synchronous flows.
