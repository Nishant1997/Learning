# SOLID Principles in Practice

## 1. What It Is and Why It Matters

SOLID helps teams design code that can evolve with fewer regressions.
It is not a rulebook to maximize abstractions.

- S: Single Responsibility
- O: Open/Closed
- L: Liskov Substitution
- I: Interface Segregation
- D: Dependency Inversion

## 2. How It Works

Practical interpretation:
- S: One module, one reason to change.
- O: Extend behavior via composition/strategy, avoid editing stable core logic.
- L: Subtypes must preserve base behavior contracts.
- I: Small interfaces around client needs.
- D: Depend on contracts, not concrete infrastructure.

## 3. Common Approaches

- Strategy pattern for O and D.
- Ports and adapters for D.
- Contract tests to protect L.
- Feature-specific interfaces for I.

## 4. Build From Scratch (Java Sketch)

```java
public interface DiscountPolicy {
    Money apply(Money subtotal);
}

public final class NoDiscountPolicy implements DiscountPolicy {
    public Money apply(Money subtotal) { return subtotal; }
}

public final class SeasonalDiscountPolicy implements DiscountPolicy {
    public Money apply(Money subtotal) {
        return subtotal.multiply(new BigDecimal("0.90"));
    }
}

public final class CheckoutService {
    private final DiscountPolicy discountPolicy;

    public CheckoutService(DiscountPolicy discountPolicy) {
        this.discountPolicy = discountPolicy;
    }
}
```

## 5. Edge Cases and Failure Modes

- Interface explosion from over-applying DIP.
- Fragile inheritance hierarchies violating LSP.
- SRP interpreted too narrowly, creating micro-classes with no cohesion.

## 6. Interview Tradeoff Q and A

Q: Is SOLID always worth applying?
A: Apply where change frequency and complexity justify it. Avoid speculative abstractions.

Q: How do you verify LSP?
A: Define behavior contracts and test all implementations with the same contract test suite.

## 7. When Not To Use

- Avoid abstraction-first design for prototypes.
- Avoid introducing interfaces for classes with no alternate implementation need.
