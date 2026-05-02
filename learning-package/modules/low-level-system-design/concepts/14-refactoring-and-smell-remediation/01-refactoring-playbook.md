# Refactoring and Smell Remediation

## 1. What It Is and Why It Matters

Refactoring improves internal structure without changing external behavior.
It is critical for long-lived codebases.

## 2. How It Works

Common smells:
- God class
- Long method
- Primitive obsession
- Feature envy
- Shotgun surgery

Refactoring sequence:
1. Add characterization tests.
2. Refactor in small safe steps.
3. Keep behavior unchanged.
4. Re-run full tests after each step.

## 3. Common Approaches

- Extract class/method.
- Replace conditional with polymorphism.
- Introduce value objects.
- Encapsulate collections.

## 4. Build From Scratch (Java Sketch)

```java
// Before: switch on payment type in one giant method
// After: polymorphic handlers
public interface PaymentHandler {
    PaymentType type();
    PaymentResult handle(PaymentRequest request);
}

public final class PaymentRouter {
    private final Map<PaymentType, PaymentHandler> handlers;

    public PaymentResult route(PaymentRequest request) {
        PaymentHandler handler = handlers.get(request.type());
        return handler.handle(request);
    }
}
```

## 5. Edge Cases and Failure Modes

- Large unsafe refactors without tests.
- Mixing behavior changes with structural changes.
- Incomplete rollback strategy.

## 6. Interview Tradeoff Q and A

Q: How do you refactor safely under delivery pressure?
A: Small increments, strong tests, feature flags where needed, and isolated PRs.

## 7. When Not To Use

- Avoid broad refactor waves right before critical releases unless risk is controlled.
