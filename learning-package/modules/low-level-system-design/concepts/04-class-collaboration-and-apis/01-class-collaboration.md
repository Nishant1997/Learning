# Class Collaboration and API Design

## 1. What It Is and Why It Matters

Low-level design quality depends on how classes collaborate, not just class count.
Good collaboration reduces coupling and clarifies ownership.

## 2. How It Works

Collaboration principles:
- Tell, do not ask (avoid deep object graph navigation).
- Push behavior into owning objects.
- Keep method contracts explicit (inputs, outputs, errors).

```text
Bad: controller -> order -> customer -> wallet -> balance
Good: controller -> paymentService.charge(orderId)
```

API contract essentials:
- Preconditions and postconditions.
- Error model: checked business errors vs runtime failures.
- Idempotency where retries are possible.

## 3. Common Approaches

- Command-query separation for clean APIs.
- Domain services for cross-entity workflows.
- Builder pattern for complex object construction.

## 4. Build From Scratch (Java Sketch)

```java
public sealed interface ChargeResult permits ChargeSuccess, ChargeDeclined {}

public record ChargeSuccess(String paymentId) implements ChargeResult {}
public record ChargeDeclined(String reasonCode) implements ChargeResult {}

public interface PaymentService {
    ChargeResult charge(OrderId orderId, Money amount);
}

public final class CheckoutFacade {
    private final PaymentService paymentService;

    public CheckoutFacade(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
}
```

## 5. Edge Cases and Failure Modes

- Leaky API: exposing JPA entities directly in service contracts.
- Ambiguous method names: process() doing five different tasks.
- Incomplete error model: returning null for business failures.

## 6. Interview Tradeoff Q and A

Q: Facade vs direct service calls?
A: Facade simplifies clients and centralizes workflow but can become a bottleneck if overloaded.

Q: Exception vs result type?
A: Use result type for expected business outcomes, exceptions for truly exceptional failures.

## 7. When Not To Use

- Do not add facade layers for trivial two-class interactions.
- Do not over-seal APIs when extension by other modules is required.
