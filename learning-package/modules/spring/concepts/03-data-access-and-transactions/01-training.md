# Data Access and Transactions — Training

## What Is This

Spring Data JPA provides a repository abstraction that eliminates boilerplate CRUD code and gives you JPQL-based queries via method naming conventions. `@Transactional` is Spring's declarative transaction boundary, wrapping methods in a database transaction managed by `PlatformTransactionManager`. Together they form the persistence layer of most Spring Boot services.

---

## Where and Why to Use

| Situation | Use |
|---|---|
| Standard CRUD on a relational DB | Spring Data `JpaRepository` |
| Custom queries with a familiar API | `@Query` with JPQL or native SQL |
| Atomic multi-repository operations | `@Transactional` on the service method |
| Complex reporting/aggregation queries | JDBC Template or jOOQ |
| High-throughput bulk inserts | Spring Data JDBC or JDBC Template |

---

## Syntax at a Glance

| Annotation / Class | Purpose |
|---|---|
| `@Entity` | Maps a class to a DB table |
| `@Id` | Marks the primary key field |
| `@GeneratedValue` | Auto-generates PK values |
| `@Column` | Column mapping options (name, nullable, length) |
| `@OneToMany` / `@ManyToOne` | Relationship mapping |
| `@Transactional` | Declares a transaction boundary on a method/class |
| `@Query` | Custom JPQL or native SQL on repository method |
| `@Modifying` | Marks a `@Query` as UPDATE/DELETE |
| `@Lock(LockModeType)` | Applies optimistic/pessimistic locking |
| `@Version` | Optimistic locking version field |
| `JpaRepository<T, ID>` | Repository interface with CRUD + pagination |
| `Pageable` | Pagination and sorting parameters |
| `@EntityGraph` | Eagerly fetch specified associations |

---

## Code Examples

### A. Entity with version-based optimistic locking
```java
@Entity
@Table(name = "orders")
public class Order {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private int version;

    private String customerId;
    private String status;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();
}
```

### B. Repository with custom queries
```java
public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.customerId = :customerId")
    List<Order> findByCustomerIdWithItems(@Param("customerId") String customerId);

    @Modifying
    @Query("UPDATE Order o SET o.status = :status WHERE o.id = :id")
    void updateStatus(@Param("id") Long id, @Param("status") String status);

    Page<Order> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
}
```

### C. Service with transaction boundary
```java
@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        inventoryClient.reserve(request.items());  // external call before locking
        Order order = Order.from(request);
        return orderRepository.save(order);
    }

    public Order get(Long id) {
        return orderRepository.findById(id)
            .orElseThrow(() -> new OrderNotFoundException(id));
    }
}
```

### D. Pessimistic lock for inventory
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT i FROM Inventory i WHERE i.productId = :productId")
Optional<Inventory> findByProductIdForUpdate(@Param("productId") String productId);
```

---

## Problems It Solves

1. **Boilerplate CRUD** — without Spring Data, every repo needs manual `EntityManager` calls for `find`, `persist`, `merge`, `delete`. Spring Data eliminates this.
2. **N+1 queries** — lazy loading associations in a loop produces N+1 queries. `JOIN FETCH` / `@EntityGraph` solves it declaratively.
3. **Partial failure** — without `@Transactional` on the service, two repository calls in one method can partially commit (first saves, second throws, inconsistent state). `@Transactional` makes them atomic.
4. **Concurrent update corruption** — `@Version` with optimistic locking prevents two concurrent writers from both committing their version — the second gets `OptimisticLockException`.
5. **Checked exception rollback** — by default, Spring only rolls back on `RuntimeException`. Being explicit with `rollbackFor` prevents silent commits on checked exceptions.

---

## Methods and APIs

**JpaRepository<T, ID>**
- `save(T)` — insert or update (uses `@Version` for optimistic check)
- `findById(ID)` → `Optional<T>`
- `getReferenceById(ID)` — proxy, no SELECT until accessed
- `findAll(Pageable)` → `Page<T>`
- `deleteById(ID)`
- `existsById(ID)`

**@Transactional attributes**
- `readOnly = true` — optimises for SELECT-only; disables dirty checking
- `rollbackFor` — trigger rollback on specified checked exception
- `noRollbackFor` — suppress rollback for specific exceptions
- `isolation` — `READ_COMMITTED` (default), `REPEATABLE_READ`, `SERIALIZABLE`
- `propagation` — `REQUIRED` (default, join or create), `REQUIRES_NEW` (always new), `NESTED`
- `timeout` — max seconds; throws `TransactionTimedOutException`

---

## Best Practices

1. **`@Transactional` on the service, not the repository** — one service method may call multiple repositories; the service owns the transaction boundary.
2. **Use `readOnly = true` on read methods** — hints Hibernate to skip dirty checking and snapshot creation; reduces memory pressure.
3. **Never expose entities from controllers** — map to DTOs at the service layer.
4. **Count queries in tests** — add an assertion on query count (via `datasource-proxy`) in key service tests to catch N+1 regressions.
5. **Use `@Modifying` + `@Transactional` for bulk updates** — individual `save()` calls in a loop generate N UPDATE statements; a single `@Query`/`@Modifying` generates one.

---

## Gotchas and Pitfalls

1. **`@Transactional` on private methods is ignored** — Spring AOP proxy only intercepts public methods. Put `@Transactional` only on public service methods.
2. **`@Transactional` self-invocation bypass** — `this.transactionalMethod()` inside the same class bypasses the AOP proxy. Use injection or restructure.
3. **`LazyInitializationException` outside transaction** — accessing a lazy association after the entity session is closed throws this. Fix by loading the association before the service method returns, or using `@Transactional(readOnly = true)`.
4. **Checked exceptions not rolled back** — by default, `@Transactional` does NOT rollback for checked exceptions. Add `rollbackFor` explicitly.
5. **Flushing order** — JPA flushes dirty state before executing a `@Modifying` query only if `clearAutomatically = true` is set. Without it, stale in-memory state may be read after the bulk update.

---

## Recall Drills

1. Write a repository with a JOIN FETCH query from memory.
2. Explain why `@Transactional` on the repository (not service) can cause inconsistency.
3. Explain how `@Version` prevents a dirty write.
4. Explain the default rollback behaviour and how to change it.
5. Explain `readOnly = true` and when to use it.

---

## References

- Spring Data JPA: https://docs.spring.io/spring-data/jpa/reference/jpa.html
- JPA Transactions: https://docs.spring.io/spring-framework/reference/data-access/transaction.html
- Hibernate User Guide: https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html
