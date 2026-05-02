# Domain Modeling and Invariants

## 1. What It Is and Why It Matters

Domain modeling encodes business rules into objects so invalid states are hard to represent.
Invariants are always-true rules of the domain.

Examples:
- Order total must equal sum of item totals plus tax.
- Shipment cannot be delivered before shipped.

## 2. How It Works

Principles:
- Make illegal states unrepresentable where possible.
- Keep invariants close to aggregate root.
- Use value objects for rule-rich concepts.

```text
Aggregate Root -> validates command -> applies state transition
```

## 3. Common Approaches

- Rich domain model for complex business workflows.
- Anemic model only for simple CRUD domains.
- Domain events to expose state transitions.

## 4. Build From Scratch (Java Sketch)

```java
public final class Shipment {
    private ShipmentStatus status;

    public void markShipped() {
        if (status != ShipmentStatus.CREATED) throw new IllegalStateException();
        status = ShipmentStatus.SHIPPED;
    }

    public void markDelivered() {
        if (status != ShipmentStatus.SHIPPED) throw new IllegalStateException();
        status = ShipmentStatus.DELIVERED;
    }
}
```

## 5. Edge Cases and Failure Modes

- Rules split across controller/service/entity with inconsistent enforcement.
- Direct database writes bypassing invariant checks.
- Mutable lists exposed from aggregates.

## 6. Interview Tradeoff Q and A

Q: Where should invariant checks live?
A: In aggregate root methods and value object constructors, not only at API edges.

## 7. When Not To Use

- Avoid rich models when domain is truly simple and mostly CRUD.
