# Data Access and Transactions — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: JPA basics, repository usage, transaction annotation awareness.*

**Q1. What is JPA and what problem does it solve?**
> JPA (Jakarta Persistence API) is a standard specification for mapping Java objects to relational database tables. It solves the object-relational impedance mismatch — you work with objects and JPA translates operations to SQL. Hibernate is the most common JPA implementation.

**Q2. What does `@Entity` do?**
> It marks a class as a JPA entity — an object that maps to a database table. The class must have a no-arg constructor and a field annotated with `@Id`. Each instance corresponds to one row.

**Q3. What does `@Transactional` do?**
> It wraps the method in a database transaction. If the method completes normally, the transaction is committed. If it throws an unchecked exception (`RuntimeException`), it is rolled back by default.

**Q4. What is the difference between `findById()` and `getReferenceById()`?**
> `findById()` executes a SELECT immediately and returns `Optional<T>`. `getReferenceById()` returns a proxy without immediately loading the entity — the SELECT is deferred until you access a non-id field. Use `getReferenceById()` when you only need the ID for a foreign-key association.

**Q5. What does a Spring Data repository interface give you out of the box?**
> Extending `JpaRepository<T, ID>` automatically provides CRUD operations (`save`, `findById`, `findAll`, `delete`) plus pagination and sorting, all without writing SQL or implementation code.

---

## Level 2: Mid-Level (2–5 years)
*Tests: transaction boundaries, N+1 diagnosis, locking strategies, custom queries.*

**Q1. Should `@Transactional` live on the service or the repository? Why?**
> On the service. Repositories have their own transaction by default, but a service method often calls multiple repositories. Without `@Transactional` on the service, each repository call runs in its own short transaction — partial failures leave inconsistent data. The service transaction wraps all repository calls into one atomic unit.

**Q2. What is the N+1 query problem and how do you fix it?**
> It happens when loading a list of entities triggers one additional query per entity to load a related association. For example, loading 100 orders then one query per order to load its items = 101 queries. Fix with `JOIN FETCH` in JPQL or `@EntityGraph` to eagerly load the association in one query.

**Q3. What is the difference between `OPTIMISTIC` and `PESSIMISTIC` locking?**
> Optimistic locking (via `@Version` field) assumes low contention — it lets two transactions read concurrently but throws `OptimisticLockException` if both try to update the same version. No DB lock is held. Pessimistic locking (via `@Lock(PESSIMISTIC_WRITE)`) acquires a DB-level row lock on read. Use optimistic for low-contention data, pessimistic for high-contention payment or inventory flows.

**Q4. What does `@Modifying` do and when do you need it?**
> `@Modifying` tells Spring Data that a `@Query` is a DML statement (UPDATE or DELETE), not a SELECT. Without it, Spring Data throws an exception. Pair it with `@Transactional` at the service layer.

**Q5. When do `@Transactional` rollbacks happen by default?**
> By default, a rollback is triggered only by unchecked exceptions (`RuntimeException` and `Error`). Checked exceptions do NOT trigger rollback by default. To rollback on a specific checked exception: `@Transactional(rollbackFor = MyCheckedException.class)`.

---

## Level 3: Senior (5–8 years)
*Tests: complex transaction scenarios, isolation levels, performance diagnosis.*

**Q1. Walk through what happens during a `@Transactional` method that throws an exception.**
> Spring's AOP proxy intercepts the method call and starts a transaction via `PlatformTransactionManager`. The method executes. If a `RuntimeException` propagates past the proxy, the proxy calls `transactionManager.rollback()`. If the method returns normally, the proxy commits. If a checked exception propagates, the transaction is committed by default unless `rollbackFor` is specified.

**Q2. Your endpoint regresses from 50ms to 800ms after a model change. How do you diagnose it?**
> Enable SQL logging and count queries for one request. Check for N+1 patterns. Use `p6spy` or DB slow-query logs to find the slowest SQL. Check `EXPLAIN ANALYZE` on the slow query to verify index use. Add a query-count assertion in the test to prevent regression.

**Q3. Explain the tradeoffs between `READ_COMMITTED` and `REPEATABLE_READ` isolation levels.**
> `READ_COMMITTED` (default in PostgreSQL): reads the latest committed data on each SELECT — allows non-repeatable reads but has low contention. `REPEATABLE_READ`: the transaction sees a snapshot from its start time — the same row always returns the same value. Required for payment flows where two reads of the same balance must be consistent. Higher contention cost.

**Q4. You are seeing `LockTimeoutException` intermittently in your payment service. Diagnose and fix.**
> Check DB `pg_locks` for contention hotspots; check slow transaction log. Reduce transaction scope — load, compute, then write, and never hold a lock during external calls. Consider `skip locked` for queue workloads. Use optimistic locking if contention is actually low and conflicts are rare.

---

## Level 4: Staff / Principal (8+ years)
*Tests: distributed transaction design, JPA vs alternatives, architectural patterns.*

**Q1. Design the transaction architecture for checkout: order creation, inventory reservation, and payment. Handle partial failures.**
> Do not use distributed 2PC — it is slow and fragile. Use the Saga pattern: (1) reserve inventory atomically; (2) create the order; (3) charge payment. For partial failure, use compensating transactions — if payment fails, release inventory and cancel order. Use idempotency keys on each step so retries do not double-write. Each step is a separate local transaction.

**Q2. When do you choose JPA, jOOQ, or JDBC Template?**
> JPA: when your data model is object-heavy, you benefit from dirty checking, and query patterns are standard CRUD. jOOQ: when SQL complexity is high (complex joins, window functions, CTEs) and you want compile-time SQL type safety. JDBC Template: for raw control, legacy migrations, or maximum performance. Avoid JPA for reporting queries, heavy aggregations, or bulk operations.

---

## Level 5: Distinguished Engineer
*Tests: CAP theorem implications, distributed systems transaction boundaries.*

**Q1. Where does the JPA transaction model break down in distributed services, and what replaces it?**
> JPA transactions work within one database connection — they are inherently local. In distributed systems, two services cannot share a JDBC transaction. ACID guarantees cannot cross network boundaries. What replaces it: eventual consistency via event-driven Sagas — each service does a local ACID transaction, emits a domain event, and a coordinator handles compensation on failure. The fundamental shift: design for failure isolation and compensability, not global atomicity.
