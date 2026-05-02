# Transactions, Distributed Transactions, and the Saga Pattern

---

## 1. What It Is and the Problem It Solves

A **transaction** groups multiple operations such that either all succeed or all fail — avoiding partial updates that leave the system in an inconsistent state.

**The classic problem**: transferring money between accounts.
```
Account A: -$100
Account B: +$100
```
If the system crashes between these two, A has lost $100 but B never received it. A transaction prevents this.

In distributed systems, the problem compounds: operations span **multiple services or databases**. There's no built-in distributed transaction across microservices. This is the hardest consistency problem in distributed systems.

---

## 2. How It Works

### ACID Properties

| Property | Meaning | Violation Example |
|----------|---------|------------------|
| **Atomicity** | All-or-nothing. If any step fails, all changes are rolled back. | Partial bank transfer |
| **Consistency** | A transaction brings DB from one valid state to another. All constraints hold. | Negative bank balance |
| **Isolation** | Concurrent transactions don't interfere with each other. | Dirty read between transactions |
| **Durability** | Committed transactions survive crashes. | Data loss after commit but before disk write |

### Transaction Isolation Levels

Isolation has levels — lower levels allow more concurrency but introduce anomalies.

| Level | Dirty Read | Non-Repeatable Read | Phantom Read | Performance |
|-------|-----------|---------------------|-------------|-------------|
| **Read Uncommitted** | ✓ possible | ✓ possible | ✓ possible | Fastest |
| **Read Committed** | ✗ prevented | ✓ possible | ✓ possible | Good (Postgres default) |
| **Repeatable Read** | ✗ | ✗ | ✓ possible | Medium (MySQL InnoDB default) |
| **Serializable** | ✗ | ✗ | ✗ | Slowest (highest isolation) |

**Anomaly definitions:**
```
Dirty Read: Transaction A reads data that Transaction B has written but not yet committed.
            B rolls back → A read data that never existed.

Non-Repeatable Read: A reads a row, B updates it and commits, A reads the same row → different value.

Phantom Read: A reads a set of rows with WHERE clause. B inserts a new row matching WHERE.
              A re-reads → different set of rows (the "phantom").

Lost Update: A and B both read x=10, both write x+1. One update is lost → x=11 not 12.
```

**Optimistic vs Pessimistic Concurrency:**
```
Pessimistic: Lock the row before reading → no one else can modify until you commit.
  SELECT ... FOR UPDATE;  -- Exclusive row lock
  Good for: high conflict rate, short transactions.
  Bad for: long-held locks blocking throughput.

Optimistic: No lock on read. On update, check if row changed since you read it.
  UPDATE orders SET status='shipped', version=version+1
  WHERE id=42 AND version=5;  -- If 0 rows updated → conflict!
  Good for: low conflict rate, long read windows.
  Bad for: high conflict rate (many retries).
```

### Distributed Transactions

In microservices, an operation spans multiple services:
```
Order Service → Inventory Service (reserve stock)
             → Payment Service (charge card)
             → Notification Service (send email)

All must succeed or all must roll back.
No shared database → no single ACID transaction.
```

#### Approach 1: Two-Phase Commit (2PC)

```
Phase 1 — Prepare:
  Coordinator → Service A: "Prepare to commit"
  Coordinator → Service B: "Prepare to commit"
  Services write to local log, lock resources, respond READY/ABORT

Phase 2 — Commit or Roll back:
  If all READY → Coordinator → "Commit"
  If any ABORT → Coordinator → "Rollback"

             ┌── Order DB ──┐
             │  PREPARE     │
Coordinator ─┤              ├─ All YES → COMMIT
             │  PREPARE     │
             └── Payment DB ┘
```

**Problems with 2PC:**
- Coordinator is a SPOF (single point of failure). If coordinator crashes after prepare but before commit → all participants hold locks indefinitely (blocking protocol).
- High latency: 2 round trips minimum before any service can release locks.
- Doesn't work across services with different databases (distributed lock across Redis + Postgres + DynamoDB?).
- Used by: databases internally, some distributed SQL systems (Spanner uses Paxos-based variant).

#### Approach 2: Saga Pattern (Preferred for Microservices)

**The fundamental insight**: break the operation into a sequence of local transactions, each with a compensating transaction that undoes its effect.

```
Saga: Create Order
  T1: Order Service    → Create order (pending)         | C1: Cancel order
  T2: Inventory Service → Reserve stock                  | C2: Release stock
  T3: Payment Service  → Charge card                    | C3: Refund charge
  T4: Notification     → Send confirmation              | C4: Send cancellation

Happy path: T1 → T2 → T3 → T4 ✅

Failure at T3 (payment decline):
  T3 fails → execute compensations in reverse:
  C2: Release stock ← C2 executes
  C1: Cancel order  ← C1 executes
  Result: system returns to consistent state (order cancelled, stock released)
```

**Two Saga implementations:**

**Choreography (event-driven):**
```
OrderService creates order → publishes "OrderCreated" event
InventoryService receives "OrderCreated" → reserves stock → publishes "StockReserved"
PaymentService receives "StockReserved" → charges card → publishes "PaymentCompleted"
OrderService receives "PaymentCompleted" → marks order confirmed

Failure:
PaymentService can't charge → publishes "PaymentFailed"
InventoryService receives "PaymentFailed" → releases stock → publishes "StockReleased"
OrderService receives "StockReleased" → cancels order

Pros: Loose coupling, simple services, no coordinator.
Cons: Hard to track saga state; circular event dependencies; hard to debug.
```

**Orchestration (coordinator-driven):**
```
OrderSaga (Orchestrator) controls the flow:
  1. Call InventoryService.reserve(orderId, items)
  2. Call PaymentService.charge(orderId, amount)
  3. Call NotificationService.send(orderId)
  On any failure: call compensations in reverse order

Pros: Clear saga logic in one place; easy to audit and debug.
Cons: Orchestrator is a central service (but stateless — state in DB).
```

### Outbox Pattern (Reliable Event Publishing)

The problem: you save data to DB and then publish an event to Kafka. If the server crashes between these two operations, the event is lost.

```
BAD:
  UPDATE orders SET status='shipped' WHERE id=42;
  kafka.publish("order-shipped", {orderId: 42});   ← Crash here → event lost

GOOD (Outbox Pattern):
  BEGIN TRANSACTION;
    UPDATE orders SET status='shipped' WHERE id=42;
    INSERT INTO outbox (event_type, payload) VALUES ('order-shipped', '{"orderId":42}');
  COMMIT;   ← Atomic: both DB update and outbox entry
  
  Background "outbox relay" process:
    SELECT * FROM outbox WHERE processed=false;
    kafka.publish(row.event_type, row.payload);
    UPDATE outbox SET processed=true WHERE id=row.id;
```

The outbox entry is committed in the same transaction as the data change. Even if the relay crashes, it re-reads unprocessed rows and re-publishes (idempotent consumers needed).

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **PostgreSQL** | Full ACID; Serializable isolation via SSI; Advisory locks; `FOR UPDATE SKIP LOCKED` for queue patterns |
| **CockroachDB** | Distributed ACID across shards; Postgres-compatible SQL |
| **Google Spanner** | Globally distributed ACID transactions using TrueTime |
| **AWS DynamoDB Transactions** | `TransactWriteItems` across up to 100 items atomically (DynamoDB-only, same region) |
| **Axon Framework (Java)** | Event sourcing + CQRS + Saga orchestration framework |
| **Cadence / Temporal** | Saga orchestration as durable workflows; handles retries, failures, compensations |
| **MassTransit (also Saga)** | .NET message bus with saga state machine |
| **Debezium** | Change Data Capture — reads DB WAL to implement outbox pattern |

---

## 4. How to Build From Scratch

### Saga Orchestrator (Java)

```java
@Service
public class OrderSagaOrchestrator {

    @Transactional
    public OrderResult createOrder(CreateOrderCommand command) {
        // Step 1: Create order
        Order order = orderService.createPending(command);

        try {
            // Step 2: Reserve inventory
            inventoryService.reserve(order.getId(), command.getItems());

            try {
                // Step 3: Charge payment
                paymentService.charge(order.getId(), command.getAmount());

                // Step 4: Confirm
                orderService.confirm(order.getId());
                notificationService.sendConfirmation(order.getId());

                return OrderResult.success(order.getId());

            } catch (PaymentException e) {
                // Compensate Step 2
                inventoryService.release(order.getId());
                orderService.cancel(order.getId(), "PAYMENT_FAILED");
                throw e;
            }

        } catch (InventoryException e) {
            // Compensate Step 1
            orderService.cancel(order.getId(), "OUT_OF_STOCK");
            throw e;
        }
    }
}
```

### Optimistic Locking (Spring + JPA)

```java
@Entity
public class Product {
    @Id
    private Long id;
    private int stockCount;

    @Version  // ← JPA manages this field automatically
    private long version;
}

@Transactional
public void decrementStock(Long productId, int quantity) {
    Product product = productRepository.findById(productId).orElseThrow();
    if (product.getStockCount() < quantity) throw new InsufficientStockException();
    product.setStockCount(product.getStockCount() - quantity);
    productRepository.save(product);
    // If another transaction modified this product since we read it,
    // JPA throws OptimisticLockException → caller retries
}
```

### FOR UPDATE SKIP LOCKED (Queue Pattern)

```sql
-- Claim the next N jobs without blocking on locked rows:
SELECT * FROM jobs
WHERE status = 'pending'
ORDER BY priority DESC, created_at ASC
LIMIT 10
FOR UPDATE SKIP LOCKED;
-- Multiple workers can claim different jobs concurrently without deadlock
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Saga partial compensation failure** | Compensation C2 fails after C3 succeeds → partial undo | Compensating transactions must be idempotent and retryable; use retry + dead-letter queue for failed compensations |
| **Deadlock** | T1 locks row A, waits for B; T2 locks row B, waits for A → circular wait | Consistent lock ordering; use optimistic locking; DB detects and kills one transaction (catches them but performance impact) |
| **2PC coordinator failure** | Coordinator crashes after PREPARE but before COMMIT → participants hold locks indefinitely | Use a distributed coordinator with durable WAL (Paxos/Raft); prefer Saga over 2PC in microservices |
| **Lost outbox event** | Server crashes after DB commit but before event published | Outbox pattern: event written to DB in same transaction; relay retries until published |
| **Duplicate event due to retry** | Outbox relay re-publishes after partial delivery → consumer sees duplicate | Consumers must be idempotent (deduplication by event ID) |
| **Long-running Saga timeout** | Payment takes 30s; inventory has been reserved; user cancels → stale reservation | Saga timeout with compensation; reservation TTL (auto-released after N minutes) |
| **Dirty read despite READ COMMITTED** | READ COMMITTED prevents dirty reads but not phantom reads within a report query | Use REPEATABLE READ or Serializable for report/batch transactions |

---

## 6. Interview Tradeoff Q&A

**Q: How would you implement a distributed transaction across Order Service, Inventory Service, and Payment Service?**
> I would use the Saga pattern with orchestration. The Saga orchestrator (e.g., implemented with Temporal/Cadence or a simple state machine in a service) sequences: (1) create order, (2) reserve inventory, (3) charge payment, (4) confirm order. Each step has a compensating transaction. On failure at step 3 (payment fails): release inventory (step 2 compensation), cancel order (step 1 compensation). I use the Outbox Pattern to ensure that events triggering saga steps are published atomically with the corresponding state change. Consumers are idempotent to handle at-least-once delivery.

**Q: Why is 2PC considered problematic in microservices?**
> Three reasons: (1) Blocking protocol — if the coordinator crashes after sending PREPARE but before COMMIT, all participants hold their locks indefinitely until the coordinator recovers. This can take minutes and blocks all other access. (2) Participants must use the same "coordinator protocol" — hard to implement across heterogeneous services (REST service + Redis + external payment API can't all participate in the same 2PC). (3) High latency — minimum 2 round trips across the entire participant set. The Saga pattern avoids these by using local transactions with compensations, accepting eventual consistency instead of attempting distributed atomicity.

**Q: What is the Outbox Pattern and why is it important?**
> The outbox pattern solves the dual-write problem: you need to update a database AND publish a message, but you can't do both atomically. Solution: write the event to an `outbox` table in the same local database transaction as the business data change. A separate relay process reads unpublished outbox records and publishes to Kafka/SQS. Even if the relay crashes, it re-reads on restart and re-publishes. Consumers must be idempotent (deduplicate by event ID). This gives you "exactly once" effective delivery even with at-least-once transport.

**Q: How do you choose between optimistic and pessimistic locking?**
> Use optimistic locking when: conflict rate is low (most reads don't collide), read-heavy operations span long periods, and you prefer retrying on conflict over holding locks. E.g., editing a form where two users rarely edit the same field. Use pessimistic locking when: conflict rate is high (queue workers claiming jobs), operations are short, and you can't afford the cost of retrying failed optimistic operations. E.g., flight seat reservation where many users try the same seat. `SELECT FOR UPDATE SKIP LOCKED` is the sweet spot for worker queues: locks claimed rows and skips already-locked ones — workers proceed in parallel without conflicts.

---

## 7. When NOT to Use These

- **Using Serializable isolation everywhere**: it prevents all anomalies but significantly reduces throughput due to lock contention. Use READ COMMITTED (Postgres default) for most cases; upgrade to Repeatable Read or Serializable only for specific transactions that need it (batch reports, critical financial operations).
- **2PC for microservices**: operational complexity + coordinator SPOF + blocking protocol. Always prefer Saga pattern for cross-service operations.
- **Saga for everything**: Sagas are complex; compensating transactions are hard to design and test. Strong ACID within a single service's database is simpler and more reliable. Minimize operations that span multiple services.
- **Optimistic locking in high-conflict scenarios**: in a flash sale where 10,000 users try to buy the last item, 9,999 will get `OptimisticLockException` and retry — creating a thundering herd and wasted DB work. Use pessimistic locking or a Redis-based atomic decrement instead.
