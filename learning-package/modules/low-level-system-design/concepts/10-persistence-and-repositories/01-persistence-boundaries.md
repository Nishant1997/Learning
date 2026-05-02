# Persistence Boundaries and Repository Design

## 1. What It Is and Why It Matters

Persistence boundaries define where object model ends and data model begins.
Good boundaries prevent ORM leakage and improve testability.

## 2. How It Works

Guidelines:
- Domain layer depends on repository interfaces only.
- Infrastructure layer maps domain objects to storage schema.
- Keep transactions scoped to use-case boundaries.

## 3. Common Approaches

- Repository pattern for aggregate roots.
- Unit of Work for multi-entity atomic updates.
- Outbox pattern for reliable event publishing.

## 4. Build From Scratch (Java Sketch)

```java
public interface OrderRepository {
    Optional<Order> findById(OrderId id);
    void save(Order order);
}

@Service
public final class PlaceOrderTxService {
    private final OrderRepository orderRepository;

    @Transactional
    public void place(Order order) {
        orderRepository.save(order);
    }
}
```

## 5. Edge Cases and Failure Modes

- Exposing JPA entities directly to API layer.
- Lazy loading surprises in business logic.
- Long transactions holding locks across remote calls.

## 6. Interview Tradeoff Q and A

Q: Why repository pattern?
A: It isolates domain logic from storage concerns and supports easier tests and migrations.

## 7. When Not To Use

- Avoid custom repository abstractions that duplicate mature ORM features without added value.
