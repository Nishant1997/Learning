# Requirements to Objects

## 1. What It Is and Why It Matters

Low-level design starts by translating requirements into object responsibilities.
If this step is weak, you get god classes, leaky abstractions, and hard-to-test code.

Core objective:
- Convert use cases into explicit responsibilities.
- Keep each class focused on one reason to change.
- Define clear boundaries between domain logic, orchestration, and infrastructure.

## 2. How It Works

```text
Requirement -> Use cases -> Domain concepts -> Responsibilities -> Classes/Interfaces
```

Example (food delivery order placement):
- Requirement: place order, validate cart, reserve inventory, take payment.
- Domain concepts: Cart, Order, Payment, InventoryReservation.
- Responsibilities:
  - OrderService orchestrates workflow.
  - PricingPolicy computes totals.
  - InventoryGateway reserves stock.
  - PaymentGateway charges user.

Checklist:
1. Identify invariants first (what must always hold true).
2. Separate policy from workflow.
3. Separate domain model from external integrations.

## 3. Common Approaches

- Use case first modeling (good for interviews and greenfield design).
- Domain-driven modeling with aggregates and value objects.
- CRC cards (Class, Responsibility, Collaboration) for quick exploration.

## 4. Build From Scratch (Java Sketch)

```java
public final class PlaceOrderUseCase {
    private final CartRepository cartRepository;
    private final PricingPolicy pricingPolicy;
    private final InventoryGateway inventoryGateway;
    private final PaymentGateway paymentGateway;
    private final OrderRepository orderRepository;

    public OrderId execute(UserId userId) {
        Cart cart = cartRepository.getActiveCart(userId);
        Money total = pricingPolicy.calculate(cart);
        inventoryGateway.reserve(cart.items());
        PaymentReceipt receipt = paymentGateway.charge(userId, total);
        Order order = Order.createFrom(cart, receipt);
        orderRepository.save(order);
        return order.id();
    }
}
```

## 5. Edge Cases and Failure Modes

- Hidden invariant: discount applied before tax in one service and after tax in another.
- Overloaded service class: orchestration + pricing + validation + persistence in one class.
- Shared mutable DTOs across layers causing accidental coupling.

## 6. Interview Tradeoff Q and A

Q: Where should validation live?
A: Keep invariant validation in domain model, input format validation at API boundary, and business-rule checks in policy/domain services.

Q: How do you avoid god classes?
A: Split by responsibility and lifecycle. Use small policy objects and gateways; keep orchestrator thin.

## 7. When Not To Use

- Do not over-model tiny scripts or one-off batch jobs.
- Do not force DDD complexity for simple CRUD-only admin tools.
