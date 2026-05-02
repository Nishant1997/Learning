# Event-Driven Patterns — Outbox, Idempotency, Event Sourcing, CQRS

---

## 1. What It Is and the Problem It Solves

Event-driven architecture treats every state change as an event. Instead of services calling each other synchronously ("do this for me right now"), they emit events ("this happened") and interested services react asynchronously.

The challenge: **dual-write problem**. When you save to DB and publish to Kafka in the same operation, they can be inconsistent:

```
// Naive: BROKEN dual-write
orderRepository.save(order);         // DB write succeeds
kafkaTemplate.send("orders", event); // What if this fails? DB has order, Kafka doesn't.
// OR:
kafkaTemplate.send("orders", event); // Kafka write succeeds
orderRepository.save(order);         // DB crashes → Kafka has event, DB doesn't.
```

The patterns below solve this and related distributed systems problems.

---

## 2. The Patterns

### 2.1 Outbox Pattern — Guaranteed Event Publishing

```
          ┌──────────────────────┐
          │ DB Transaction       │
          │  ┌─────────────────┐ │
          │  │ orders table    │ │
          │  │  INSERT order   │ │
          │  └─────────────────┘ │
          │  ┌─────────────────┐ │
          │  │ outbox table    │ │
          │  │  INSERT event   │ │  ← Written atomically with order
          │  └─────────────────┘ │
          └──────────────────────┘
                    ↓
          ┌──────────────────────┐
          │ Outbox Relay Process │ ← Polls outbox table OR uses CDC (Debezium)
          │ (separate thread)    │
          └──────────────────────┘
                    ↓
             [Kafka / SQS]

Database schema:
CREATE TABLE outbox_events (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_id VARCHAR(255) NOT NULL,
    event_type   VARCHAR(255) NOT NULL,
    payload      JSONB NOT NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT NOW(),
    processed    BOOLEAN DEFAULT FALSE
);
```

```java
@Transactional
public Order createOrder(CreateOrderRequest request) {
    Order order = Order.from(request);
    orderRepository.save(order);

    // Write event to outbox in SAME transaction
    OutboxEvent event = OutboxEvent.builder()
        .aggregateId(order.getId().toString())
        .eventType("OrderCreated")
        .payload(objectMapper.writeValueAsString(OrderCreatedEvent.from(order)))
        .build();
    outboxRepository.save(event);

    return order;  // Both committed or both rolled back → atomic
}

// Relay: polls and publishes (runs every 100ms or triggered by DB notify)
@Scheduled(fixedDelay = 100)
public void relayOutboxEvents() {
    List<OutboxEvent> pending = outboxRepository.findByProcessedFalseOrderByCreatedAt(Pageable.ofSize(100));
    for (OutboxEvent event : pending) {
        kafkaTemplate.send(event.getEventType(), event.getAggregateId(), event.getPayload());
        event.setProcessed(true);
    }
    outboxRepository.saveAll(pending);
}
// Better: Use Debezium to tail the outbox table WAL → no polling needed
```

### 2.2 Idempotent Consumer Pattern

At-least-once delivery means consumers receive duplicates. **Idempotent consumer**: processing the same message twice produces the same result as processing it once.

```java
@Transactional
@KafkaListener(topics = "order-created", groupId = "payment-service")
public void processPayment(OrderCreatedEvent event, Acknowledgment ack) {
    // Check: was this event already processed?
    if (processedEvents.existsById(event.getEventId())) {
        log.info("Duplicate event {}, skipping", event.getEventId());
        ack.acknowledge();
        return;
    }

    // Process payment
    Payment payment = paymentGateway.charge(event.getCustomerId(), event.getAmount());

    // Mark as processed (within same transaction as the payment record)
    processedEvents.save(new ProcessedEvent(event.getEventId(), Instant.now()));
    paymentRepository.save(payment);

    ack.acknowledge();
}

// ProcessedEvent table:
// CREATE TABLE processed_events (
//     event_id UUID PRIMARY KEY,
//     processed_at TIMESTAMP
// );
// UNIQUE constraint on event_id is the safety net
```

**Natural idempotency**: some operations are naturally idempotent without a tracking table:
- `INSERT ... ON CONFLICT DO NOTHING` (upsert)
- `UPDATE ... SET status='PAID' WHERE status != 'PAID'` (conditional)
- `IDEMPOTENCY-KEY` header pattern for payment APIs

### 2.3 Event Sourcing — Store Events, Derive State

Traditional: store current state (`order.status = "SHIPPED"`). Event sourcing: store every event that occurred, derive current state by replaying.

```
Event Store (append-only):
  orderId=123:
    [0] OrderCreated  { customerId: 456, items: [...], total: 99.99 }
    [1] OrderConfirmed { confirmedAt: 2024-01-15T10:00:00 }
    [2] PaymentCaptured { amount: 99.99, paymentId: "pay_xyz" }
    [3] ItemShipped { itemId: 1, trackingNumber: "1Z..." }
    [4] OrderDelivered { deliveredAt: 2024-01-18T14:00:00 }

Current state = fold(events) using aggregate logic:
  OrderAggregate.apply(OrderCreated) → status=PENDING
  OrderAggregate.apply(OrderConfirmed) → status=CONFIRMED
  OrderAggregate.apply(PaymentCaptured) → status=PAID
  OrderAggregate.apply(ItemShipped) → status=SHIPPING
  OrderAggregate.apply(OrderDelivered) → status=DELIVERED
```

```java
public class OrderAggregate {
    private UUID id;
    private OrderStatus status;
    private List<OrderItem> items;

    // Production: load from event store, not DB
    public static OrderAggregate rehydrate(List<DomainEvent> events) {
        OrderAggregate aggregate = new OrderAggregate();
        events.forEach(aggregate::apply);
        return aggregate;
    }

    public List<DomainEvent> handle(ConfirmOrderCommand cmd) {
        if (this.status != OrderStatus.PENDING) {
            throw new InvalidStateException("Cannot confirm order in status: " + status);
        }
        return List.of(new OrderConfirmedEvent(this.id, Instant.now()));
    }

    private void apply(DomainEvent event) {
        if (event instanceof OrderCreatedEvent e) {
            this.id = e.getOrderId();
            this.items = e.getItems();
            this.status = OrderStatus.PENDING;
        } else if (event instanceof OrderConfirmedEvent) {
            this.status = OrderStatus.CONFIRMED;
        } // ... more cases
    }
}
```

**Snapshots**: replaying 10,000 events per request is slow. Take periodic snapshots:
```
Every 100 events, persist: { aggregateId, version: 100, snapshotState: {...} }
Load: fetch latest snapshot + events after snapshot version → replay only recent events
```

### 2.4 CQRS — Command Query Responsibility Segregation

Separate the **write model** (handles commands, enforces invariants, emits events) from the **read model** (optimized query views, possibly denormalized).

```
                    Commands (write)
                         │
              ┌──────────▼──────────┐
              │   Command Handler   │
              │   (OrderAggregate)  │
              └──────────┬──────────┘
                         │ Emits events
                    [Event Bus]
                         │
              ┌──────────▼──────────┐
              │  Projection Builder  │  ← Updates read models from events
              └──────────┬──────────┘
                         │
          ┌──────────────┼──────────────┐
          ↓              ↓              ↓
   [Order Summary   [Order History  [Customer
    Table (Postgres)] Table (Postgres)] Dashboard (Redis)]

Queries hit the READ side directly (optimized, possibly cached)
Never query the write store for reads in CQRS
```

```java
// Write side: handles command
@CommandHandler
public void handle(PlaceOrderCommand cmd) {
    Order order = new Order(cmd.getCustomerId(), cmd.getItems());
    eventStore.saveAndPublish(order.getUncommittedEvents());
}

// Read side: projection builder reacts to events
@EventHandler
public void on(OrderCreatedEvent event) {
    OrderSummary summary = new OrderSummary(
        event.getOrderId(), event.getCustomerId(),
        event.getTotal(), OrderStatus.PENDING, event.getTimestamp()
    );
    orderSummaryRepository.save(summary);  // Optimized read table
}

// Query side: direct read from optimized view
@GetMapping("/orders/{orderId}/summary")
public OrderSummary getSummary(@PathVariable UUID orderId) {
    return orderSummaryRepository.findById(orderId).orElseThrow();
    // Fast read, no joins, no aggregate rehydration needed
}
```

---

## 3. Available as a Service

| Pattern | Tools / Services |
|---------|-----------------|
| **Outbox relay** | Debezium (CDC from Postgres WAL → Kafka); Spring's `@TransactionalEventListener`; AWS DMS |
| **Idempotency** | Idempotency-Key header (Stripe, Shopify APIs); AWS SQS FIFO deduplication IDs |
| **Event Sourcing** | EventStoreDB (purpose-built); Axon Framework (Java); Marten (C#); custom Kafka/Postgres |
| **CQRS orchestration** | Axon Framework (commands + events + projections); NServiceBus; MassTransit |
| **Orchestrated Sagas** | AWS Step Functions; Temporal; Axon Saga; custom orchestrator |
| **Choreographed Sagas** | Events only — each service reacts and emits next event; no central orchestrator |

---

## 4. Saga Pattern — Distributed Transactions Without 2PC

A **Saga** is a sequence of local transactions, each publishing an event to trigger the next. If a step fails, compensating transactions roll back previous steps.

```
Place Order Saga (Choreography):

  OrderService         InventoryService       PaymentService        ShippingService
       │                      │                     │                     │
       │ OrderCreated ──────→ │                     │                     │
       │                      │ InventoryReserved ──→│                     │
       │                      │                     │ PaymentProcessed ──→ │
       │                      │                     │                     │ OrderShipped
       │                      │                     │                     │
# Failure scenario:
       │                      │                     │ PaymentFailed ──────→ (all services listen)
       │ ← OrderCancelled ←── │ InventoryReleased ←─┘
```

```java
// Saga Orchestration (cleaner for complex flows)
// Central OrderSagaOrchestrator controls the flow:

@SagaOrchestrator
public class PlaceOrderSaga {
    
    @StartSaga
    @SagaEventHandler(associationProperty = "orderId")
    public void handle(OrderCreatedEvent event) {
        commandGateway.send(new ReserveInventoryCommand(event.getOrderId(), event.getItems()));
    }

    @SagaEventHandler(associationProperty = "orderId")
    public void handle(InventoryReservedEvent event) {
        commandGateway.send(new ProcessPaymentCommand(event.getOrderId(), event.getTotal()));
    }

    @SagaEventHandler(associationProperty = "orderId")
    public void handle(PaymentFailedEvent event) {
        // Compensating transaction
        commandGateway.send(new ReleaseInventoryCommand(event.getOrderId()));
        commandGateway.send(new CancelOrderCommand(event.getOrderId()));
    }

    @EndSaga
    @SagaEventHandler(associationProperty = "orderId")
    public void handle(OrderCompletedEvent event) {
        // Saga complete
    }
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Outbox relay lag** | Relay poll delay → events published seconds after DB commit | Use CDC (Debezium) WAL tailing instead of polling → near-zero lag; keep polling as fallback |
| **Snapshot corruption in Event Sourcing** | Snapshot state doesn't match events | Validate snapshot + replay events to current version and compare; regenerate snapshots on mismatch |
| **CQRS read model out of sync** | Event handler fails; read model not updated | Make projections idempotent; replay events on failure; alert on projection lag |
| **Saga stuck in intermediate state** | Step fails, compensating transaction also fails → inconsistent data | Saga timeout + alerting; manual intervention process; dead letter for failed saga commands |
| **Event schema evolution** | Old events in store, new code expects different fields | Use upcasters: transform old event schema to new before applying; always add (not change/remove) fields |
| **Idempotency table growing unboundedly** | Never clean up processed_events table | TTL cleanup: `DELETE FROM processed_events WHERE processed_at < NOW() - INTERVAL '7 days'`; correlate with message retention period |

---

## 6. Interview Tradeoff Q&A

**Q: Why is the Outbox Pattern needed? Can't you just publish to Kafka after saving to DB?**
> The dual-write problem: a DB `INSERT` and a Kafka `send()` are two separate I/O operations — there is no way to make them atomic without distributed transactions (2PC), which is impractical between Postgres and Kafka. The Outbox Pattern solves this by writing both the business data and the outbox event in **one local DB transaction** (atomic). A separate process (relay or CDC) then reads the outbox table and publishes to Kafka. If the relay fails, it retries from the outbox — at-least-once delivery, but never silent loss. Without Outbox: you could save the order but lose the Kafka event (payment never triggered), or publish the event but fail to save the order (phantom payment records).

**Q: What are the trade-offs of Event Sourcing?**
> **Benefits**: Full audit log of all state changes; replay to debug bugs; new projections can be built from history; natural fit for CQRS; immutable event store is easy to replicate. **Costs**: (1) Query complexity — you can't `SELECT * FROM orders WHERE status='PENDING'`; you need read-side projections; (2) Eventual consistency between write model (events) and read projections; (3) Schema evolution is hard — old events are immutable, so changing event schema requires upcasters; (4) Learning curve — requires aggregate, event store, projections concepts. Event Sourcing is appropriate for domains where the history *is* the business value (banking, trading, compliance) or where audit log is mandatory.

**Q: What is the difference between CQRS and Event Sourcing?**
> CQRS and Event Sourcing are independent patterns that complement each other but are separate. **CQRS**: separate your read and write data models — commands go to the write model, queries go to read-optimized projections. You can implement CQRS with a traditional CRUD write model + separate read views. **Event Sourcing**: store every domain event immutably; current state = fold of events. You can use Event Sourcing without CQRS (though it's unusual). They're often used together: Event Sourcing feeds events to CQRS projections. But a microservice can use CQRS without Event Sourcing (write to Postgres, replicate a read view to Redis).

**Q: Choreography vs Orchestration sagas — which do you choose?**
> **Choreography**: each service reacts to events and emits the next. No central coordinator — fully decoupled, but hard to understand the overall flow (must trace events across services). Hard to modify (changing the flow = changing multiple services). **Orchestration**: a central saga orchestrator sends commands and listens to events. Flow is explicit in one place — easier to understand, debug, modify, and add timeouts. Coupling exists in the orchestrator, but not between participant services. **Rule of thumb**: use choreography for simple 2-3 step flows; use orchestration for flows with 4+ steps, conditional branching, or complex compensating logic. Most teams favor orchestration at scale (Temporal, Step Functions) because visibility and debugging are far better.

---

## 7. When NOT to Use Event Sourcing / CQRS

- **Simple CRUD apps**: if your app is "edit a form, save to DB, display a table", Event Sourcing adds massive complexity for zero benefit. Use Postgres.
- **When you need strong consistency for reads**: CQRS read models are eventually consistent. If your UI must always show the immediately-committed state (e.g., bank balance), CQRS introduces UX issues.
- **When the team lacks distributed systems experience**: Event Sourcing has a steep learning curve. A mis-implemented event store is worse than a simple CRUD app.
- **When history/audit is not a business requirement**: Event Sourcing's main advantage is the immutable history. If you don't need it, the costs (complexity, eventual consistency) are not justified.
