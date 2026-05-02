# Redis Deep Dive

---

## 1. What It Is and the Problem It Solves

Redis (Remote Dictionary Server) is an in-memory data structure store used as a cache, message broker, queue, session store, rate limiter, and pub/sub system. It is not just a key-value store — its rich data structures enable solving many architectural problems without a specialized service.

**Why Redis specifically?**
- Single-threaded command execution → atomic operations by design, no mutex needed.
- In-memory, so operations take microseconds (0.1–1ms over network).
- 10+ data structures: strings, hashes, lists, sets, sorted sets, bitmaps, HyperLogLog, streams, geospatial, JSON (w/ RedisJSON module).
- Optional persistence (RDB snapshots + AOF append-only log).
- Pub/Sub for lightweight messaging.
- Lua scripting for complex atomic multi-step operations.

---

## 2. How It Works

### Data Structures and Their Use Cases

#### String
```redis
SET user:42:name "Alice"
GET user:42:name                    → "Alice"
SET counter 0
INCR counter                        → 1   (atomic increment)
INCRBY counter 10                   → 11
SETNX lock:resource "owner"         → 1 (set if Not eXists — distributed lock primitive)
SET key value EX 3600               → Store with TTL of 3600 seconds
```

Use for: caching any serialized object (JSON blob), counters, distributed locks, session tokens.

---

#### Hash (like a map / object)
```redis
HSET user:42 name "Alice" email "alice@example.com" age 30
HGET user:42 name           → "Alice"
HGETALL user:42             → { name: Alice, email: ..., age: 30 }
HINCRBY user:42 age 1       → 31

# Memory efficient: Hashes are stored as a compact listpack internally when small (<128 fields, <64 bytes/value)
```

Use for: user profiles, product attributes, configuration objects. More memory-efficient than serializing to JSON string.

---

#### List (doubly-linked list)
```redis
RPUSH queue:jobs  "job:1" "job:2"    # Push to right (enqueue)
LPOP  queue:jobs                     # Pop from left (dequeue) → "job:1"
BRPOP queue:jobs 30                  # Blocking pop, wait up to 30s (job queue consumer)
LRANGE queue:jobs 0 -1               # View all (0 to end)
LLEN  queue:jobs                     # Length
```

Use for: task queues (LPOP consumers), activity feeds (RPUSH, trim to 100 items), recent history.

---

#### Set (unordered, unique values)
```redis
SADD  active:users "user:42" "user:55"  # Add members
SISMEMBER active:users "user:42"       → 1 (yes)
SMEMBERS  active:users                 → {"user:42", "user:55"}
SCARD     active:users                 → 2 (count)
SUNION    set:a set:b                  # Union
SINTER    set:a set:b                  # Intersection (common followers)
SDIFF     set:a set:b                  # Members in a but not b

# Real use case:
SADD  user:42:follows "user:55" "user:66"
SADD  user:55:follows "user:66" "user:77"
SINTER user:42:follows user:55:follows → {"user:66"} (mutual follows)
```

Use for: unique visitors, membership checks, social graph (followers/following), tags.

---

#### Sorted Set (ZSet — scored, ordered)
```redis
ZADD  leaderboard 1000 "alice"
ZADD  leaderboard 2500 "bob"
ZADD  leaderboard 1750 "carol"
ZRANK  leaderboard "alice"         → 0 (rank 0 = lowest score)
ZREVRANK leaderboard "bob"         → 0 (rank 0 = highest score in ZREV)
ZRANGE  leaderboard 0 -1 WITHSCORES → [alice:1000, carol:1750, bob:2500]
ZREVRANGE leaderboard 0 9 WITHSCORES → top 10 by score descending
ZINCRBY leaderboard 500 "alice"    → score = 1500
ZRANGEBYSCORE leaderboard 1000 2000 → members with score between 1000-2000
```

Use for: leaderboards, rate limiter sliding window (score = timestamp), delay queues (score = scheduled execution time), range queries.

---

#### Bitmap
```redis
SETBIT  daily:active:2024-05-02  42  1   # User 42 was active today
GETBIT  daily:active:2024-05-02  42      → 1
BITCOUNT daily:active:2024-05-02        → count of 1-bits (daily active users)
BITOP AND result day1 day2              # Users active BOTH days
```

Use for: daily active users, feature flag per user (1 bit per user = very memory efficient, 1 byte stores 8 users), attendance tracking.

---

#### HyperLogLog (approximate cardinality)
```redis
PFADD  hll:visitors "user:42" "user:55" "user:66"
PFADD  hll:visitors "user:42"    # Duplicate — no effect
PFCOUNT hll:visitors              → 3 (approx, ≤0.81% error)
PFMERGE combined hll:day1 hll:day2  # Merge two HLLs
```

Use for: unique visitor count (occupies fixed ~12KB regardless of cardinality).
Do NOT use for: exact counts, sets where membership lookup is needed.

---

#### Stream (append-only log)
```redis
# Like Kafka but simpler
XADD orders * productId 42 quantity 1 userId 100
XADD orders * productId 99 quantity 2 userId 200

XREAD COUNT 10 STREAMS orders 0   # Read from beginning
XREAD BLOCK 0 STREAMS orders $    # Block for new messages (like consumer)

# Consumer groups (like Kafka consumer groups)
XGROUP CREATE orders processing 0
XREADGROUP GROUP processing worker1 COUNT 5 STREAMS orders >  # Fetch 5 unprocessed
XACK orders processing <message-id>  # Ack after processing
```

Use for: lightweight event streaming, audit logs, activity feeds, IoT sensor data.

---

### Pub/Sub
```redis
# Subscriber
SUBSCRIBE channel:orders

# Publisher (different client)
PUBLISH channel:orders '{"orderId":42,"status":"shipped"}'
→ Subscriber receives immediately
```

**Important limitations of Redis Pub/Sub:**
- Fire-and-forget: if subscriber is offline, message is lost.
- No message history or persistence.
- Better alternative for durability: Redis Streams (above) or Kafka.

---

### Persistence

```
RDB (Redis Database Snapshot):
  BGSAVE: fork process → write full snapshot to dump.rdb
  Configurable: save after N writes in M seconds: "save 900 1" (save every 15min if ≥1 change)
  Fast recovery: load single file on restart
  Risk: data between last snapshot and crash is lost

AOF (Append-Only File):
  Every write command appended to aof file
  Replay on restart rebuilds full dataset
  fsync policies:
    always: fsync every write (max durability, ~2x slower)
    everysec: fsync every second (lose max 1s data — recommended)
    no: let OS decide (fast, less safe)
  Compaction: BGREWRITEAOF rewrites AOF to minimal form

Best practice: RDB + AOF enabled (fastest recovery via RDB, catch up with AOF)
```

---

### Redis Cluster

```
Cluster topology (sharding built-in):
  16384 hash slots split across master nodes.
  Key → hash slot: CRC16(key) % 16384
  Each master owns a range of slots.

              ┌─ Master A (slots 0–5460)
              │    └─ Replica A
3 Master ─────┼─ Master B (slots 5461–10922)
Cluster       │    └─ Replica B
              └─ Master C (slots 10923–16383)
                   └─ Replica C

Automatic failover:
  If Master A fails, Replica A promoted to master.
  Clients reconnect to new master.
  CLUSTER FAILOVER command for manual failover.

Hash tags for co-location:
  {user:42}:profile and {user:42}:orders → same slot (same key prefix in {})
  Required for multi-key operations (MGET, transactions)
```

---

### Distributed Lock (Redlock Algorithm)

```java
// Simple lock (single Redis node):
String lockId = UUID.randomUUID().toString();
boolean locked = redisTemplate.opsForValue()
    .setIfAbsent("lock:resource", lockId, Duration.ofSeconds(10)); // SET NX PX

if (locked) {
    try {
        // Critical section
    } finally {
        // Only release if we still hold the lock (compare-and-delete)
        String script = "if redis.call('get',KEYS[1]) == ARGV[1] then "
                      + "return redis.call('del',KEYS[1]) else return 0 end";
        redisTemplate.execute(new DefaultRedisScript<>(script, Long.class),
            List.of("lock:resource"), lockId);
    }
}

// Redlock (multi-node quorum lock, for high availability):
// Acquire lock on N/2+1 of N independent Redis nodes within TTL
// See: Antirez's Redlock algorithm — controversial, use with care
```

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **AWS ElastiCache for Redis** | Managed, Multi-AZ, auto-failover, encryption (in-transit + at-rest), cluster mode |
| **AWS MemoryDB for Redis** | Redis-compatible but with durable primary (all writes go to multi-AZ WAL) — no data loss on failover |
| **GCP Memorystore for Redis** | Managed Redis; basic and standard tier (with replica) |
| **Azure Cache for Redis** | Managed Redis; standard tier = primary+replica; enterprise = Redis Enterprise cluster |
| **Redis Cloud** | Official Redis hosted service; Redis Enterprise features (search, JSON, ML) |
| **Upstash** | Serverless Redis with per-request pricing; global replication; REST API (edge-friendly) |

---

## 4. How to Build From Scratch (Key Patterns)

### Rate Limiter using Sorted Set (Sliding Window)

```java
public boolean isAllowed(String userId, int windowSeconds, int maxRequests) {
    String key = "ratelimit:" + userId;
    long now = System.currentTimeMillis();
    long windowStart = now - (windowSeconds * 1000L);

    // Lua script for atomicity
    String script = """
        local key = KEYS[1]
        local windowStart = ARGV[1]
        local now = ARGV[2]
        local maxRequests = tonumber(ARGV[3])
        
        redis.call('ZREMRANGEBYSCORE', key, '-inf', windowStart)  -- Remove old entries
        local count = redis.call('ZCARD', key)
        
        if count < maxRequests then
            redis.call('ZADD', key, now, now)   -- Add current request
            redis.call('EXPIRE', key, ARGV[4])  -- Window expiry
            return 1  -- Allowed
        end
        return 0  -- Rejected
        """;

    Long result = redisTemplate.execute(
        new DefaultRedisScript<>(script, Long.class),
        List.of(key),
        String.valueOf(windowStart), String.valueOf(now),
        String.valueOf(maxRequests), String.valueOf(windowSeconds * 2));

    return result != null && result == 1L;
}
```

### Session Store

```java
@Configuration
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 1800)  // 30min TTL
public class SessionConfig {}

// Spring automatically stores HttpSession in Redis
// Keys: spring:session:sessions:<sessionId>
// User sees consistent session across all app instances
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Key space too large** | Unbounded keys added (one per user request, never expire) → OOM | Always set TTL on every cache key; configure `maxmemory` + `maxmemory-policy: allkeys-lru` |
| **Hot key (hotspot)** | One key hit millions of times/sec → single Redis node CPU bottleneck | Local cache layer in front; key splitting (add suffix `key:0..N`, round-robin); Redis cluster sharding |
| **KEYS * in production** | O(N) scan of all keys blocks Redis for seconds → everything stalls | Never use KEYS in production; use SCAN (cursor-based, O(1) per call) |
| **Pub/Sub message loss** | Subscriber disconnects briefly; no persistence in pub/sub | Use Redis Streams with consumer groups for reliable delivery |
| **Single-threaded saturation** | Long-running Lua script blocks all commands | Keep Lua scripts short; avoid expensive loops; redis 7.0+ thread I/O but still single-threaded dispatch |
| **Pipelining not used for bulk** | 100 INCR commands sent individually: 100 network round trips | Use PIPELINE: batch commands, one round trip for all |
| **Data loss on failover with ElastiCache** | By default, async replication → replica might be 1–2 writes behind | Use MemoryDB for Redis (synchronous durable replication) for zero-loss |
| **Connection pool exhaustion** | Too many app threads competing for few Redis connections | Use connection pool (Lettuce's reactive or pool mode); monitor pool metrics |

---

## 6. Interview Tradeoff Q&A

**Q: How would you implement a real-time leaderboard with Redis?**
> Use a Sorted Set: `ZADD leaderboard <score> <userId>`. Increment score: `ZINCRBY leaderboard <delta> <userId>`. Top 10: `ZREVRANGE leaderboard 0 9 WITHSCORES`. User rank: `ZREVRANK leaderboard <userId>`. Score around user: `ZREVRANGEBYSCORE leaderboard <score+delta> <score-delta>`. This works at scale because all operations are O(log N). For 10M users, the sorted set fits in ~500MB RAM. For multiple leaderboards (weekly/monthly), use key prefix: `leaderboard:weekly`, reset weekly via a background job.

**Q: What are the consistency guarantees of Redis Pub/Sub?**
> Redis Pub/Sub is at-most-once. Messages are delivered to currently connected subscribers. If a subscriber disconnects (even for a millisecond), published messages during that time are lost permanently — there's no backlog, no persistence, no replay. For reliable messaging, use Redis Streams with consumer groups: messages are persisted in the stream, consumers acknowledge processing, unacknowledged messages can be re-delivered, and new consumers can read from any point in history.

**Q: What is the difference between ElastiCache for Redis and MemoryDB?**
> ElastiCache Redis: in-memory primary, async replication to replica. On failover (primary dies), the replica is promoted — but any writes not yet replicated (typically <1s) are lost. Good for caching where losing a few entries is acceptable. MemoryDB for Redis: all writes go to a distributed transaction log (Multi-AZ WAL) before being acknowledged. On failover, zero data loss — the new primary replays the WAL. Use MemoryDB when Redis is your primary database (not just cache), or when data loss is unacceptable (e.g., main session store for financial apps).

**Q: How does Redis achieve high throughput despite being single-threaded?**
> The bottleneck in most systems is I/O, not CPU. Redis uses a non-blocking I/O event loop (based on `epoll` / `kqueue`). The single thread handles network I/O for thousands of clients via multiplexed I/O without blocking — while one client's data is being read from the network, another's response is being written. On modern hardware, Redis sustains 1M+ simple operations per second. Redis 6.0+ added I/O threading for network reads/writes (while command processing stays single-threaded), improving throughput further on multi-core machines.

---

## 7. When NOT to Use Redis

- **As your only persistent database for important data**: Redis is primarily in-memory. Even with AOF durability, Redis is slower than a proper WAL-based database (Postgres) for write durability. Use Redis alongside a primary database, not instead of it. Exception: MemoryDB for Redis if you need Redis APIs with database-grade durability.
- **Large binary blobs** (>10MB values): Redis is not designed for large objects — they'll fragment memory and slow pipelining. Store large files in S3/object storage; keep only metadata/URL in Redis.
- **Full-text search**: Redis doesn't do full-text indexing natively (RedisSearch module adds this, but Elasticsearch is more capable for complex search).
- **Complex queries with joins**: use a relational database. Redis data structures are flat — aggregating across types requires application-level logic.
- **Multi-key transactions across cluster shards**: in Redis Cluster, keys on different slots can't be in the same transaction. Design keys with hash tags or reconsider using a single-node Redis or a different database.
