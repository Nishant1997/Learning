# Object Modeling and UML Basics

## 1. What It Is and Why It Matters

Object modeling defines entities, value objects, and their relationships.
UML is a communication language, not the goal itself.

A good model improves readability, testability, and extension safety.

## 2. How It Works

Key modeling units:
- Entity: identity + lifecycle (Order, User).
- Value object: immutable value semantics (Money, Address).
- Aggregate root: consistency boundary for updates.

Simple class view:

```text
Order (aggregate root)
  - id: OrderId
  - items: List<OrderItem>
  - status: OrderStatus
  + confirm()
  + cancel(reason)

OrderItem
  - productId
  - quantity
  - unitPrice: Money
```

Sequence view for place order:

```text
Controller -> PlaceOrderUseCase -> CartRepo
Controller -> PlaceOrderUseCase -> InventoryGateway
Controller -> PlaceOrderUseCase -> PaymentGateway
Controller -> PlaceOrderUseCase -> OrderRepo
```

## 3. Common Approaches and Tools

- UML class and sequence diagrams for interviews.
- C4-style component diagrams to show service boundaries.
- Lightweight text diagrams (ASCII) for docs and code reviews.

## 4. Build From Scratch (Java Sketch)

```java
public final class Money {
    private final BigDecimal amount;
    private final Currency currency;

    public Money add(Money other) {
        if (!currency.equals(other.currency)) throw new IllegalArgumentException();
        return new Money(amount.add(other.amount), currency);
    }
}

public final class Order {
    private final OrderId id;
    private OrderStatus status;

    public void confirm() {
        if (status != OrderStatus.CREATED) throw new IllegalStateException();
        status = OrderStatus.CONFIRMED;
    }
}
```

## 5. Edge Cases and Failure Modes

- Modeling everything as entities (missing value objects).
- Mutable value objects causing subtle bugs.
- Overusing inheritance where composition is better.

## 6. Interview Tradeoff Q and A

Q: Entity vs value object?
A: Entity has identity across time; value object is defined only by its attributes and should be immutable.

Q: Why aggregate roots?
A: They enforce invariants and prevent uncontrolled updates to internal objects.

## 7. When Not To Use

- Do not produce heavyweight UML for very small changes.
- Do not optimize diagrams over executable design clarity.
