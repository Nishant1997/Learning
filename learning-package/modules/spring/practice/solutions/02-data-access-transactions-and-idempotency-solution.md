# Solution 02: Data Access, Transactions, and Idempotency

## Problem Restatement
Prevent duplicate orders on retries, avoid inventory oversell under concurrency, and protect query performance.

## Assumptions
1. Database supports unique constraints and transactional updates.
2. Idempotency key comes from client or gateway.
3. Stock updates must be strongly consistent.

## Use Cases
1. Payment gateway retries that replay the same create-order request.
2. Flash-sale inventory where multiple users compete for the last units.
3. Growing order traffic where query inefficiency starts impacting p95 latency.

## Solution Design
1. Idempotency:
- Persist `(idempotencyKey, requestHash, responseSnapshot, status, createdAt)`.
- Same key + same hash returns cached response.
- Same key + different hash returns `409 CONFLICT`.

2. Stock consistency:
- Use atomic conditional update (`available >= requested`).
- If update count is zero, return out-of-stock business error.

3. Query performance:
- Detect N+1 and slow queries with SQL logs and p95 latency.
- Add query-count assertions for critical endpoint tests.

## Coding Example
```java
@Entity
@Table(name = "idempotency_record", uniqueConstraints = @UniqueConstraint(columnNames = "keyValue"))
class IdempotencyRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false) String keyValue;
    @Column(nullable = false) String requestHash;
    @Lob String responseJson;
    @Column(nullable = false) String status;
}

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    @Modifying
    @Query("""
        update Inventory i
        set i.available = i.available - :qty
        where i.sku = :sku and i.available >= :qty
        """)
    int reserve(@Param("sku") String sku, @Param("qty") int qty);
}

@Service
class CheckoutService {
    @Transactional
    public OrderResult placeOrder(String idemKey, CreateOrderRequest req) {
        // 1) Find/create idempotency record.
        // 2) Compare hash and replay cached response if same.
        // 3) Reserve stock atomically.
        // 4) Save order and response snapshot.
        return OrderResult.success("order-123");
    }
}
```

## Test Strategy
1. Idempotency tests:
- Same key and same payload returns same order id.
- Same key and different payload returns conflict.

2. Concurrency tests:
- Run two concurrent purchases when stock=1, assert only one success.

3. Performance regression tests:
- Assert query count for `/orders/{id}` remains within threshold.

## Observability
1. Metrics:
- `idempotency.replay.count`
- `inventory.reserve.conflict.count`
- `db.query.latency.p95`

2. Logs:
- `requestId`, `idempotencyKey`, `orderId`, `reserveResult`.

## Rollout and Rollback
1. Rollout:
- Enable idempotency enforcement in shadow mode first.
- Compare duplicate-order rate before hard enforcement.

2. Rollback trigger:
- Checkout failure rate rises above SLO by 2x baseline for 15 minutes.

3. Rollback action:
- Disable strict conflict response temporarily.
- Keep atomic stock update in place (do not rollback safety path).
