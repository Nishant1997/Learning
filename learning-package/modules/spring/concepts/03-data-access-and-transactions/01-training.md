# Data Access and Transactions - Training

## Objective
Learn Spring Data JPA in a practical way so you can model entities correctly, write robust repositories, and keep transaction behavior safe.

## 1) Concepts You Must Understand

1. Entity represents persisted domain state and should not be your external API DTO.
2. Repository abstracts CRUD and simple query logic.
3. Transaction boundary should usually be in service layer.
4. Read/write correctness under concurrency matters more than just passing tests.

Common failure types to recognize:
1. N+1 query issue from lazy relationship traversal.
2. Duplicate writes during retries without idempotency.
3. Lost updates in concurrent modifications.

## 2) Code: How To Use It

### A. Entity + repository basics
```java
@Entity
@Table(name = "orders")
public class OrderEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String customerId;

	@Column(nullable = false)
	private BigDecimal amount;

	// getters/setters omitted for brevity
}

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
	List<OrderEntity> findByCustomerId(String customerId);
}
```

### B. Service transaction boundary
```java
@Service
public class OrderService {

	private final OrderRepository orderRepository;

	public OrderService(OrderRepository orderRepository) {
		this.orderRepository = orderRepository;
	}

	@Transactional
	public OrderEntity createOrder(String customerId, BigDecimal amount) {
		OrderEntity entity = new OrderEntity();
		entity.setCustomerId(customerId);
		entity.setAmount(amount);
		return orderRepository.save(entity);
	}
}
```

### C. Query optimization with explicit fetch
```java
public interface OrderQueryRepository extends JpaRepository<OrderEntity, Long> {

	@Query("select o from OrderEntity o where o.customerId = :customerId")
	List<OrderEntity> findForCustomer(@Param("customerId") String customerId);
}
```

## 3) Widely Used Methods and Annotations

JPA and Spring Data annotations:
1. `@Entity`, `@Table`, `@Id`, `@GeneratedValue`
2. `@Column`, `@ManyToOne`, `@OneToMany`, `@JoinColumn`
3. `@Transactional`
4. `@Version` for optimistic locking

Repository methods used frequently:
1. `save(...)`
2. `findById(...)`
3. `findAll(...)`
4. `existsById(...)`
5. `deleteById(...)`
6. Derived queries like `findByStatusAndCreatedAtAfter(...)`

Query helpers:
1. `@Query(...)`
2. `Pageable` and `Page<T>` for pagination
3. `Sort` for deterministic ordering

## 4) Recall Drills

1. Write a minimal `@Entity` and `JpaRepository` from memory.
2. Explain when to put `@Transactional` at service method level.
3. Explain one strategy to avoid N+1 queries.
4. Explain optimistic locking with `@Version` in one minute.

## 5) References

1. Spring Data JPA Reference: https://docs.spring.io/spring-data/jpa/reference/
2. JPA Entity Mapping (Hibernate User Guide): https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html
3. Spring Transaction Management: https://docs.spring.io/spring-framework/reference/data-access/transaction.html
