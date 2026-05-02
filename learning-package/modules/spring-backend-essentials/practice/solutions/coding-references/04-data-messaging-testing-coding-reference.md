# Data, Messaging, and Testing Coding Reference

## Flyway Migration Example
```sql
-- V1__create_orders.sql
CREATE TABLE orders (
  id VARCHAR(64) PRIMARY KEY,
  customer_id VARCHAR(64) NOT NULL,
  status VARCHAR(32) NOT NULL,
  created_at TIMESTAMP NOT NULL
);
```

```sql
-- V2__add_idempotency_key.sql
ALTER TABLE orders ADD COLUMN idempotency_key VARCHAR(128);
CREATE UNIQUE INDEX uq_orders_idempotency_key ON orders(idempotency_key);
```

## Idempotent Consumer Skeleton
```java
import org.springframework.stereotype.Service;

@Service
class OrderEventConsumer {
    private final ProcessedEventRepository processed;

    OrderEventConsumer(ProcessedEventRepository processed) { this.processed = processed; }

    public void consume(OrderEvent event) {
        if (processed.existsByEventId(event.eventId())) {
            return;
        }
        // business side-effect
        processed.save(new ProcessedEvent(event.eventId()));
    }
}

record OrderEvent(String eventId, String orderId, String status) {}
```

## Testcontainers + WireMock Test Skeleton
```java
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class CheckoutIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Test
    void shouldCreateOrder() {
        // arrange real DB, stub external API with WireMock
        // act call endpoint
        // assert persisted record + response contract
    }
}
```

interface ProcessedEventRepository {
    boolean existsByEventId(String eventId);
    void save(ProcessedEvent event);
}

record ProcessedEvent(String eventId) {}
```