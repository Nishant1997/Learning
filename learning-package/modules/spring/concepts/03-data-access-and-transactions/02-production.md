# Data Access and Transactions — Production Issues

---

## Issue Type 1: N+1 Query Problem

**Symptoms:** A list endpoint that previously returned in 50ms now takes 800ms. DB CPU spikes on list requests. Slow query logs show hundreds of near-identical SELECT statements.

**How to Identify:**
- Enable `spring.jpa.show-sql=true` + `spring.jpa.properties.hibernate.format_sql=true` and count queries for one request in a dev environment.
- Add `p6spy` or `datasource-proxy` to count queries per request in test.
- Slow query log shows pattern: 1 SELECT for parent, then N identical SELECTs for children.

**Debug Steps:**
1. Identify the lazy association being traversed in a loop.
2. Check if `@OneToMany` or `@ManyToOne` uses `FetchType.LAZY` (default) and is accessed after the session closes.
3. Add a query-count assertion in the service test to break the build on regression.

**Fix / Mitigation:**
```java
// BAD: triggers N+1 — one query per order to load items
public List<OrderSummary> getAllOrders() {
    return orderRepository.findAll().stream()
        .map(o -> new OrderSummary(o.getId(), o.getItems().size()))  // lazy load here
        .toList();
}

// GOOD: JOIN FETCH loads everything in one query
public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.status = :status")
    List<Order> findByStatusWithItems(@Param("status") String status);
}

// ALTERNATIVE: @EntityGraph
@EntityGraph(attributePaths = {"items", "items.product"})
List<Order> findByCustomerId(String customerId);
```

---

## Issue Type 2: Transaction Not Rolling Back

**Symptoms:** After an exception in a service method, some data is committed and some is not. Inconsistent state in the database. No exception is logged but data is partial.

**How to Identify:**
- Check if the exception thrown is a checked exception (not a `RuntimeException`).
- Check if `@Transactional` is on a `private` method.
- Check if the method is called via `this.method()` from within the same class (proxy bypass).

**Debug Steps:**
1. Check exception type: `@Transactional` only rolls back on `RuntimeException` by default.
2. Check visibility: `@Transactional` on `private` methods is silently ignored by the AOP proxy.
3. Enable `logging.level.org.springframework.transaction=DEBUG` — logs every transaction begin/commit/rollback.
4. Check if the exception is caught inside the `@Transactional` method and not re-thrown.

**Fix / Mitigation:**
```java
// BAD: checked exception does not trigger rollback by default
@Transactional
public void processOrder(Order order) throws PaymentException {
    orderRepository.save(order);
    paymentService.charge(order);  // throws PaymentException (checked) — NOT rolled back
}

// GOOD: specify rollback for checked exceptions
@Transactional(rollbackFor = PaymentException.class)
public void processOrder(Order order) throws PaymentException { ... }

// ALSO GOOD: use unchecked exception
@Transactional
public void processOrder(Order order) {
    orderRepository.save(order);
    try {
        paymentService.charge(order);
    } catch (PaymentException ex) {
        throw new PaymentProcessingException("Charge failed", ex);  // unchecked
    }
}
```

---

## Issue Type 3: LazyInitializationException

**Symptoms:** `org.hibernate.LazyInitializationException: failed to lazily initialize a collection, no session`. Happens on some requests unpredictably or after a code refactor.

**How to Identify:**
- Stack trace points to an entity field access (`getItems()`, `getAddress().getCity()`).
- This access happens outside a `@Transactional` boundary — the Hibernate session is already closed.
- Common trigger: serialising an entity to JSON in a controller after the service's transaction has committed.

**Debug Steps:**
1. Find where the lazy association is accessed relative to the `@Transactional` boundary.
2. Check if `spring.jpa.open-in-view=true` (default in Spring Boot) — this masks the problem by keeping the session open for the entire request. Disable it to surface the issue.
3. Identify all associations on the entity that are accessed outside transactions.

**Fix / Mitigation:**
```yaml
# First: disable open-in-view to surface all lazy access issues
spring:
  jpa:
    open-in-view: false
```
```java
// Fix 1: fetch eagerly what you need inside the transaction
@Transactional(readOnly = true)
public OrderDetailResponse getOrderDetail(Long id) {
    Order order = orderRepository.findByIdWithItems(id)
        .orElseThrow(() -> new OrderNotFoundException(id));
    return OrderDetailResponse.from(order);  // map here, inside transaction
}

// Fix 2: use DTO projection (no entity outside transaction)
public interface OrderSummaryProjection {
    String getOrderId();
    int getItemCount();
}
@Query("SELECT o.id as orderId, SIZE(o.items) as itemCount FROM Order o WHERE o.id = :id")
Optional<OrderSummaryProjection> findSummaryById(@Param("id") Long id);
```

---

## Issue Type 4: Database Connection Pool Exhaustion

**Symptoms:** `HikariPool-1 - Connection is not available, request timed out after 30000ms`. Service stops processing requests. Requests queue up waiting for a DB connection.

**How to Identify:**
- Check HikariCP metrics: `hikaricp.connections.active` near `hikaricp.connections.max`.
- Thread dump shows many threads WAITING in `HikariDataSource.getConnection()`.
- DB server shows slow query log — one or more queries are running for minutes.

**Debug Steps:**
1. Look for long-running transactions: DB `pg_stat_activity` or `SHOW PROCESSLIST` will show queries running for >30s.
2. Check if `@Transactional` methods make external HTTP calls while holding a DB connection — the connection is held for the duration of the external call.
3. Check pool size vs expected concurrency.

**Fix / Mitigation:**
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20          # tune based on DB capacity, not thread count
      connection-timeout: 3000       # fail fast if pool exhausted (ms)
      idle-timeout: 600000
      max-lifetime: 1800000
      leak-detection-threshold: 10000 # log if connection held >10s
```
```java
// BAD: hold DB connection while making HTTP call
@Transactional
public Order confirmOrder(String orderId) {
    Order order = orderRepository.findById(orderId).orElseThrow();
    paymentClient.charge(order);  // HTTP call while connection is held
    order.confirm();
    return orderRepository.save(order);
}

// GOOD: minimize transaction scope
public Order confirmOrder(String orderId) {
    PaymentResult result = paymentClient.charge(getOrderById(orderId));  // no transaction
    return updateOrderStatus(orderId, result);  // short transaction
}

@Transactional
private Order updateOrderStatus(String orderId, PaymentResult result) { ... }
```

---

## Issue Type 5: Optimistic Lock Conflict Spike

**Symptoms:** `OptimisticLockException` (or `ObjectOptimisticLockingFailureException`) occurs frequently for a specific entity. Retries cascade. A feature launched recently and now one DB table has lock conflicts.

**How to Identify:**
- Count `OptimisticLockException` occurrences in logs; correlate with entity type and endpoint.
- Check if multiple concurrent operations update the same row (e.g., concurrent cart update from mobile + web).
- Check the `@Version` field — if all concurrent writers increment the same row, conflicts are expected.

**Debug Steps:**
1. Identify the contention pattern: is it the same entity ID or random? Same ID = direct contention.
2. Check retry strategy: is there an exponential backoff retry on `OptimisticLockException`?
3. Evaluate whether the entity truly needs optimistic locking or if the conflicting use case should be redesigned.

**Fix / Mitigation:**
```java
// Add retry for optimistic lock conflicts
@Retryable(retryFor = OptimisticLockingFailureException.class,
           maxAttempts = 3,
           backoff = @Backoff(delay = 50, multiplier = 2, random = true))
@Transactional
public Cart addToCart(String cartId, CartItem item) {
    Cart cart = cartRepository.findById(cartId).orElseThrow();
    cart.addItem(item);
    return cartRepository.save(cart);
}

@Recover
public Cart addToCartFallback(OptimisticLockingFailureException ex, String cartId, CartItem item) {
    throw new CartConflictException("Cart was modified concurrently, please retry", ex);
}
```
