# Data Access and Transactions - Production

## Common Production Failures
1. Overselling inventory due to weak transactional checks.
2. Duplicate order writes from retries without idempotency.
3. Slow endpoints due to N+1 query patterns and poor indexing.

## Production Practices
1. Use atomic update conditions for critical counters and stock changes.
2. Pair retries with idempotency keys and dedup storage.
3. Run schema changes with migration-first and backward-compatible sequencing.
4. Monitor query latency percentiles and top SQL contributors.

## Coding Examples

```java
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
class ReservationService {
	private final InventoryRepository inventoryRepository;

	ReservationService(InventoryRepository inventoryRepository) {
		this.inventoryRepository = inventoryRepository;
	}

	@Transactional
	void reserveOrFail(String sku, int qty) {
		int updated = inventoryRepository.reserve(sku, qty);
		if (updated == 0) throw new IllegalStateException("Insufficient stock");
	}
}
```

```java
@Entity
class PaymentRequest {
	@Id String idempotencyKey;
	String orderId;
	String status;
}

@Service
class PaymentService {
	private final PaymentRequestRepository requestRepository;

	@Transactional
	public PaymentResult charge(String idempotencyKey, String orderId) {
		return requestRepository.findById(idempotencyKey)
				.map(existing -> PaymentResult.from(existing.getStatus()))
				.orElseGet(() -> {
					PaymentRequest request = new PaymentRequest();
					request.setIdempotencyKey(idempotencyKey);
					request.setOrderId(orderId);
					request.setStatus("SUCCESS");
					requestRepository.save(request);
					return PaymentResult.success();
				});
	}
}
```

Confidence Boost: These examples show exactly how to prevent oversell and duplicate charges in real systems.

## Operational Checklist
1. Transaction boundaries are documented per critical flow.
2. Rollout scripts include rollback and data-fix strategy.
3. DB alerts exist for lock contention and connection pool exhaustion.

## Try It Yourself (15-20 min)
1. Implement an atomic stock reserve query and verify it prevents oversell under concurrent requests.
2. Add idempotency-key handling for one write endpoint and prove duplicate calls do not double-charge.
3. Define transaction boundaries for checkout flow and document rollback behavior for each step.
