# SQL vs NoSQL, Replication, Sharding, and Indexing

---

## 1. What It Is and the Problem It Solves

Choosing the right database is one of the most consequential architectural decisions. The fundamental split is between **SQL (relational)** and **NoSQL** databases — but the real question is always: **what does your data look like, how will you access it, and what guarantees do you need?**

Beyond selection, every database at scale needs two things:
- **Replication**: copies of data on multiple nodes for availability and read scaling.
- **Sharding**: distributing data across multiple nodes for write scaling beyond one machine's capacity.

And **indexing** is the difference between a query that runs in 1ms and one that takes 30 seconds.

---

## 2. How It Works

### SQL vs NoSQL — The Real Comparison

| Dimension | SQL (Relational) | NoSQL |
|-----------|-----------------|-------|
| **Data model** | Tables, rows, columns, foreign keys | Documents, key-value, column-family, graph |
| **Schema** | Strict, enforced (migrations required) | Flexible, schema-on-read |
| **Joins** | Native, efficient | Expensive or unsupported — denormalize instead |
| **Transactions** | ACID, multi-table, multi-row | Often single-document; distributed ACID varies |
| **Query language** | SQL — expressive, standardized | API-based or limited query DSL |
| **Scaling reads** | Read replicas | Usually built-in horizontal scaling |
| **Scaling writes** | Challenging — sharding is manual in most systems | Often designed for horizontal write scaling |
| **Consistency** | Strong (by default) | Often eventual |
| **Best for** | Complex queries, reporting, normalized data, strong consistency | Simple access patterns, huge scale, flexible schemas, document-centric |

**When to choose SQL (PostgreSQL, MySQL):**
- Complex relationships between entities (orders → items → products → categories).
- Ad-hoc reporting, analytics, complex filtering.
- Financial data where ACID across tables is mandatory.
- Your access patterns aren't fully known upfront.

**When to choose NoSQL:**
- **Document store (MongoDB, DynamoDB)**: user-specific nested data (a user's profile with all their preferences) accessed by a single key.
- **Wide-column (Cassandra, HBase)**: time-series, high-write throughput, predictable query patterns by partition key.
- **Key-value (Redis, DynamoDB)**: simple lookup by key, extreme speed.
- **Graph (Neo4j, AWS Neptune)**: relationship-traversal queries (social network, fraud detection, recommendation graph).
- **Search (Elasticsearch)**: full-text search, faceting, aggregation at scale.

---

### Indexing

An index is a separate data structure (typically a B-Tree or LSM-Tree) that maps index key → row location, enabling lookups without full table scans.

```
Without index:
  SELECT * FROM orders WHERE user_id = 42;
  → Full table scan: O(N) rows examined

With index on user_id:
  → B-Tree lookup: O(log N) to find leaf → follow pointer to row

B-Tree index structure:
             [50]
           /      \
        [25]      [75]
       /    \    /    \
    [10]  [30] [60]  [90]
  ↓ Rows sorted: can do range queries
```

#### Index Types

**B-Tree index** (default in Postgres/MySQL):
```
Good for: =, <, >, BETWEEN, LIKE 'prefix%', ORDER BY
Not for: LIKE '%suffix%' (can't seek into the middle of a string)
```

**Hash index**:
```
SELECT * FROM users WHERE session_token = 'abc123';
Good for: exact equality lookups only (=)
Not for: range queries (<, >, BETWEEN)
```

**Composite index (multi-column)**:
```sql
-- Index on (user_id, created_at, status)
-- Can efficiently answer:
SELECT * FROM orders WHERE user_id = 42                                  -- leftmost prefix
SELECT * FROM orders WHERE user_id = 42 AND created_at > '2024-01-01'  -- leftmost + second
-- CANNOT efficiently answer:
SELECT * FROM orders WHERE created_at > '2024-01-01'                    -- skips leftmost column
SELECT * FROM orders WHERE status = 'pending'                           -- skips first two

Rule: queries must match columns left-to-right on the index
```

**Full-text index**:
```
GIN index in Postgres / inverted index in Elasticsearch
Good for: LIKE '%search%', natural language search
```

**Partial index**:
```sql
CREATE INDEX idx_orders_pending ON orders(created_at)
WHERE status = 'pending';
-- Much smaller index, used only for pending orders query
-- Perfect for monitoring dashboards, queue workers
```

**Covering index** (include columns to avoid heap fetch):
```sql
-- Query: SELECT email FROM users WHERE username = 'alice';
-- Index on (username) INCLUDE (email)
-- → Index already has the email; no heap lookup needed → even faster
```

#### Index Anti-Patterns

```sql
-- FUNCTION in WHERE clause defeats index:
SELECT * FROM users WHERE LOWER(email) = 'alice@example.com'; -- Full scan!
-- Fix: store email lowercased, or use expression index:
CREATE INDEX idx_email_lower ON users(LOWER(email));

-- Wildcard prefix:
SELECT * FROM products WHERE name LIKE '%phone%'; -- Full scan!
-- Fix: full-text search engine (Elasticsearch) or trigram index (pg_trgm)

-- OR across different columns:
SELECT * FROM orders WHERE user_id = 42 OR product_id = 99; -- May not use index
-- Fix: UNION two indexed queries

-- High-cardinality WHERE on non-selective value:
SELECT * FROM orders WHERE status = 'completed'; -- 90% of rows = index not used by planner
-- Fix: partial index; query optimization
```

---

### Replication

Replication maintains copies of data on multiple nodes for:
- **High availability**: if primary fails, a replica is promoted.
- **Read scaling**: direct read queries to replicas, offloading primary.
- **Backup**: replicas serve as warm backups.

#### Synchronous vs Asynchronous Replication

```
Synchronous:
  Primary → Write WAL record → Wait for replica ACK → Commit → Respond to client
  ✅ Zero data loss on primary failure
  ❌ Write latency += replica round-trip (typically 1–5ms intra-AZ, 5–10ms cross-AZ)

Asynchronous (most common default):
  Primary → Write WAL record → Commit → Respond to client → Send to replica in background
  ✅ Low write latency
  ❌ If primary fails before replica catches up → replication lag → data loss window
```

#### Primary-Replica (Leader-Follower)

```
ALL writes → Primary node
READ queries → Primary OR any Replica (slight staleness acceptable)

                    ┌── Replica 1 (async)  ← read traffic
Primary (R/W) ──────┼── Replica 2 (async)  ← read traffic
                    └── Replica 3 (sync)   ← for zero-loss failover

Failover: Replica 3 (sync) promoted to primary
          Replicas 1 & 2 reconnect to new primary
```

**Replication lag**: the time between a write on primary and it appearing on replica. In read-after-write scenarios (user creates post, immediately reloads page), reading from a lagged replica shows the old state. Solutions: read from primary for the user's own writes, or use read-your-own-writes consistency (route user to the same replica, or route to primary).

#### Multi-Primary (Multi-Master)

```
Multiple nodes accept writes simultaneously.
All nodes replicate to all others.

Problem: write conflicts
  Node A: UPDATE user SET email='a@x.com' WHERE id=42  (at t=1ms)
  Node B: UPDATE user SET email='b@x.com' WHERE id=42  (at t=2ms)
  Who wins?

Conflict resolution strategies:
  - Last-write-wins (LWW): timestamp-based, loses one write silently
  - Application-level merge: application gets both versions, decides
  - CRDTs (Conflict-free Replicated Data Types): automatic mathematical merge

Use case: CRDB (CockroachDB), Cassandra (eventual consistency), geographically distributed writes

```

---

### Sharding (Horizontal Partitioning)

When a single node can't handle write throughput or dataset size.

```
Unsharded:
  All data on one DB → limited to ~10TB, ~50K writes/sec

Sharded:
  Data split across N shards
  Each shard is an independent DB (with its own replicas)

3-shard example:
  Shard 0: user_id 1–10M
  Shard 1: user_id 10M–20M
  Shard 2: user_id 20M–30M
```

#### Shard Key Selection — Critical Decision

```
Good shard key:
  - High cardinality (many unique values)
  - Evenly distributed (no hot shards)
  - Aligns with query patterns (same shard_key used in most queries)
  - Immutable (changing shard key means moving the data — very expensive)

Example: for a messaging app
  BAD key: country → most users in US, huge hot shard
  BAD key: user_id range → works initially, skews as users grow
  GOOD key: hash(user_id) → uniform distribution

For time-series:
  BAD key: timestamp → all writes go to "latest" shard (write hotspot)
  GOOD key: hash(device_id) → writes distributed by device
```

#### Cross-Shard Queries

```
Single-shard query (fast):
  SELECT * FROM orders WHERE user_id = 42;
  → Route to shard where user_id=42 lives → one query

Cross-shard query (slow, expensive):
  SELECT COUNT(*) FROM orders WHERE status = 'pending';
  → Must query ALL shards → fan-out → aggregate results
  → N queries, N round-trips, all must complete

Solutions:
  - Design schema to avoid cross-shard queries for critical paths
  - Use a secondary index (Cassandra global secondary index)
  - Denormalize: maintain an aggregate table updated on write
  - Use a separate analytics DB (BigQuery, Redshift) for cross-shard analytics
```

---

## 3. Available as a Service

| Service | Type | Notes |
|---------|------|-------|
| **PostgreSQL** (RDS, Aurora, Cloud SQL, AlloyDB) | SQL | Best RDBMS for most apps; JSON support; powerful extensions |
| **MySQL** (RDS, Aurora MySQL) | SQL | Wide ecosystem; Aurora = auto-sharding, auto-scaling storage |
| **AWS DynamoDB** | NoSQL Key-Value/Document | Serverless, auto-scaling, single-digit ms at any scale; Global Tables for multi-region |
| **MongoDB** (Atlas) | Document | Flexible document model; Atlas Search, Atlas Federated Query |
| **Apache Cassandra** (Astra DB, Keyspaces) | Wide-column | Masterless; linear write scaling; high availability by design |
| **CockroachDB** | Distributed SQL | ACID across shards; PostgreSQL-compatible; auto geo-distribution |
| **Google Spanner** | Distributed SQL | Globally consistent; TrueTime; horizontally scalable SQL |
| **Elasticsearch / OpenSearch** | Search | Full-text search; Amazon OpenSearch Service (managed) |

---

## 4. How to Build From Scratch (Patterns)

### Query Routing with Sharding (Application-Level)

```java
public class ShardRouter {
    private final List<DataSource> shards;

    public ShardRouter(List<DataSource> shards) {
        this.shards = shards;
    }

    public DataSource getShardFor(long userId) {
        int shardIndex = (int)(Math.abs(userId) % shards.size());
        return shards.get(shardIndex);
    }
}

// Usage:
DataSource shard = router.getShardFor(userId);
try (Connection conn = shard.getConnection()) {
    PreparedStatement ps = conn.prepareStatement(
        "SELECT * FROM orders WHERE user_id = ?");
    ps.setLong(1, userId);
    // ...
}
```

### Read/Write Splitter (Primary + Read Replicas)

```java
// Spring AbstractRoutingDataSource
public class ReadWriteRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        return TransactionSynchronizationManager.isCurrentTransactionReadOnly()
            ? "replica"   // @Transactional(readOnly = true) → replica
            : "primary";  // All writes → primary
    }
}

// Usage:
@Transactional(readOnly = true)  // → goes to replica
public Page<Product> listProducts(Pageable pageable) {
    return productRepository.findAll(pageable);
}

@Transactional  // → goes to primary
public Product createProduct(CreateProductRequest req) { ... }
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Hot shard / hot partition** | One shard receives disproportionate traffic (e.g., all writes for a celebrity user) | Key salting, scatter-gather, application-level rate limiting on hot keys |
| **Replication lag** | Primary is heavily loaded; replica falls behind | Monitor `replica_lag` metric; route time-sensitive reads to primary; design for eventual consistency |
| **Index bloat** | Frequent updates to indexed columns → fragmented index → slower queries | `VACUUM ANALYZE` (Postgres); rebuild indexes periodically; partial indexes |
| **N+1 query problem** | ORM generates 1 query for a list + N queries for each item's relationship | Eager loading (`JOIN FETCH`), batch loading; monitor slow query log |
| **Write amplification with too many indexes** | 5 indexes on a table → every insert/update writes to 6 places | Only index columns used in WHERE, JOIN, ORDER BY; measure; remove unused indexes |
| **Schema migration downtime** | ALTER TABLE ADD COLUMN on 500M row table blocks writes for minutes | Online schema change (pt-online-schema-change, pg_repack); GitHub's gh-ost; zero-downtime migrations with expand/contract pattern |
| **Connection pool exhaustion** | Too many app threads × too many queries → DB max_connections exceeded | Connection pooler (PgBouncer for Postgres); HikariCP tuning; async queries |
| **Cross-shard transaction failure** | 2PC coordinator crashes after preparing but before committing some shards | Use Saga pattern; design to avoid cross-shard transactions; CockroachDB/Spanner handle this natively |

---

## 6. Interview Tradeoff Q&A

**Q: How do you decide between SQL and NoSQL for a new project?**
> Start with the questions: (1) What are the primary access patterns? If you can describe them as "get X by key Y" — NoSQL may be fine. If you need "give me all orders for user X with joins to product and shipping" — SQL is better. (2) How important is schema flexibility? Rapidly evolving schemas (early startup) favor NoSQL; stable domains with data integrity requirements favor SQL. (3) What are the scale requirements? If you need geographic distribution or 1M+ writes/sec, specialized NoSQL (Cassandra, DynamoDB) scales more naturally than Postgres. In practice: start with Postgres. Move to specialized stores only when you have a clear need — premature NoSQL causes more problems than it solves.

**Q: How would you shard a database for a social network?**
> The primary entity is a User. Shard key: hash(user_id). This distributes users evenly. Most queries are user-centric: "get my posts", "get my followers" — all routed to one shard. Challenges: (1) Mutual friend queries: "friends in common between user A and user B" touch two shards — application-level fan-out and merge; (2) Timeline aggregation (posts from all users I follow): denormalization — fan-out on write, pre-compute each follower's timeline; (3) Analytics (global counts, trending): secondary analytics DB (BigQuery) or in-memory aggregation (Redis HyperLogLog for approximate counts).

**Q: What is the difference between a covering index and a regular index?**
> A regular index on column `(username)` stores `username → rowid pointer`. To fulfill `SELECT email FROM users WHERE username = 'alice'`, Postgres does: (1) index lookup by username → get rowid; (2) heap fetch: go to the actual row to get email. With a covering index: `CREATE INDEX ON users(username) INCLUDE (email)` — the email value is stored directly in the index leaf. Step 2 (the heap fetch — a random I/O) is eliminated. For high-throughput read queries, covering indexes can reduce latency by 2–10x by eliminating random heap reads.

**Q: Explain the difference between vertical and horizontal sharding.**
> Vertical sharding (partitioning by column): split a wide table — put frequently-accessed "hot" columns (id, name, status) in one table and rarely-accessed "cold" columns (bio, preferences, metadata) in another. Reduces row size, more rows fit per page, better cache efficiency. Horizontal sharding (partitioning by row): split rows across multiple DB instances by shard key. Each shard holds a subset of rows. This is the standard "sharding" discussed for scale. Vertical sharding is a schema optimization; horizontal sharding is an infrastructure operation.

---

## 7. When NOT to Use These

- **NoSQL when you have complex relational queries**: e.g., trying to do JOIN-equivalent in MongoDB or Cassandra leads to either denormalization complexity or application-level join logic that's slower and harder to maintain than Postgres.
- **Adding indexes indiscriminately**: more indexes ≠ faster queries for writes. Every index is a write amplification. Benchmark before and after; only add indexes for measured slow queries.
- **Sharding before you need it**: premature sharding adds enormous operational complexity (shard routing, cross-shard queries, rebalancing). Postgres can handle 10TB+ on a single node with read replicas. Shard when you have concrete write throughput or storage constraints that a single primary can't meet.
- **Multi-primary replication for regular transactional data**: conflict resolution is complex and often leads to silent data loss. Use it only when you truly need multi-region writes (and even then, consider CockroachDB or Spanner which handle conflicts automatically).
