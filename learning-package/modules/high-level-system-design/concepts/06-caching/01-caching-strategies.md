# Caching Strategies

---

## 1. What It Is and the Problem It Solves

Caching stores the result of an expensive operation (DB query, API call, computation) so that subsequent requests can be served from the fast store instead of repeating the expensive work.

**The fundamental tradeoff**: freshness vs performance. A cached value may be stale. You choose the acceptable staleness window (TTL) based on business requirements.

**When caching matters:**
- Database queries: microseconds from cache vs 5–50ms from DB.
- External API calls: 1ms from cache vs 200ms from third-party.
- Expensive computation: pre-computed results served instantly.
- High read-to-write ratio: same data read 1000x for each 1 write.

---

## 2. How It Works

### Cache Terminology

```
Cache Hit:  Requested key exists in cache → return from cache (fast)
Cache Miss: Key not in cache → fetch from source of truth → optionally store in cache
Cache Eviction: Cache is full → remove old/less-used entries to make room
TTL (Time-To-Live): Max age of a cache entry — after this, treat as expired
Stale: Entry exists but has expired — may still be served pending refresh
```

---

### The 4 Core Caching Patterns

#### Pattern 1: Cache-Aside (Lazy Loading)

```
Application reads:
  1. Check cache for key
  2. HIT  → return cached value
  3. MISS → query database
           → store result in cache with TTL
           → return result

Application writes:
  1. Write to database
  2. Invalidate / delete cache entry (or let TTL expire)
```

```java
public Product getProduct(String productId) {
    String cacheKey = "product:" + productId;

    // 1. Check cache
    Product cached = (Product) redisTemplate.opsForValue().get(cacheKey);
    if (cached != null) return cached;

    // 2. Miss: go to DB
    Product product = productRepository.findById(productId).orElseThrow();

    // 3. Populate cache
    redisTemplate.opsForValue().set(cacheKey, product, Duration.ofMinutes(10));

    return product;
}

public void updateProduct(Product product) {
    productRepository.save(product);
    redisTemplate.delete("product:" + product.getId());  // Invalidate
}
```

**Pros**: Simple, application controls caching logic, cache only contains what's actually requested.
**Cons**: Cache miss penalty (3 operations: check + DB + write). First request always slow. Data can be slightly stale between DB write and cache invalidation.

---

#### Pattern 2: Read-Through

```
Application always reads from cache proxy.
Cache proxy is responsible for fetching from DB on miss.

Application → Cache → DB (cache manages the fill logic, not application)
```

```
Request → Cache
          Cache HIT  → return immediately
          Cache MISS → Cache fetches from DB → stores → returns
```

**How it differs from cache-aside**: application code never directly queries the DB for cached data. The cache layer handles DB fetching automatically (via a `CacheLoader`).

```java
// Spring Cache + Caffeine (in-process)
@Cacheable(value = "products", key = "#productId", unless = "#result == null")
public Product getProduct(String productId) {
    return productRepository.findById(productId).orElseThrow();
    // Spring handles cache check before and cache population after
}

@CacheEvict(value = "products", key = "#product.id")
public void updateProduct(Product product) {
    productRepository.save(product);
}
```

**Pros**: Application code clean — no cache management logic. Cache always consistent with itself (miss → auto-fill).
**Cons**: Requires cache that supports `CacheLoader` (Caffeine, Guava Cache, Redis with @Cacheable abstraction).

---

#### Pattern 3: Write-Through

```
Application writes to cache AND database synchronously.
Every write hits both — cache is always fresh.

Application → writes to BOTH:
              ├── Cache (same transaction / immediate)
              └── Database
```

```java
public void updateProduct(Product product) {
    // Write to both simultaneously
    productRepository.save(product);                                         // DB
    redisTemplate.opsForValue().set("product:" + product.getId(), product,  // Cache
        Duration.ofMinutes(60));
}
```

**Pros**: Cache always up-to-date. No stale reads. No cold-start cache miss on frequently written data.
**Cons**: Every write also hits the cache — write overhead. Cache contains all written data, even rarely-read items (wastes memory). Write latency = DB + cache write.

---

#### Pattern 4: Write-Behind (Write-Back)

```
Application writes to cache ONLY.
Cache asynchronously flushes to database in background.

Application → Cache (sync, fast)
              Cache → DB (async, delayed, batched)
```

**Pros**: Write latency = only cache write (very fast). Writes can be batched for DB efficiency.
**Cons**: If cache crashes before flush → data loss. Complex failure recovery. Not suitable for transactional or financial data. Rarely used for general application caching.

---

### Cache Eviction Policies

When the cache is full, which entry to remove?

| Policy | Behavior | Best For |
|--------|---------|---------|
| **LRU** (Least Recently Used) | Evict the least recently accessed | General-purpose — good approximation of "useful" |
| **LFU** (Least Frequently Used) | Evict the least frequently accessed | When access frequency predicts future access better than recency |
| **TTL-based** | Evict entries older than their TTL | Time-sensitive data (prices, inventory, weather) |
| **FIFO** | Evict oldest-inserted first | Simple, but ignores access patterns |
| **Random** | Evict a random entry | Rarely used; no semantic basis |
| **MRU** (Most Recently Used) | Evict most recently used (opposite of LRU) | Specialized: when recently-used items are unlikely to be needed again |

**Practical note**: Redis uses an approximate LRU by default (samples 5 keys and evicts least-recently-accessed among them). Full LRU would be too memory-intensive to track exactly at scale.

---

### Local vs Distributed Cache

```
Local (in-process) cache:
  ┌─────────────────┐
  │   App Server A  │
  │  [Cache: 256MB] │   No network hop (nanoseconds)
  │                 │   Each server has its own cache (inconsistency between servers)
  └─────────────────┘

Distributed cache (Redis, Memcached):
  ┌──────────────┐  ┌──────────────┐
  │ App Server A │  │ App Server B │
  └──────┬───────┘  └──────┬───────┘
         │                 │
         └────────┬─────────┘
                  ▼
           [Redis Cluster]          1 network hop (~1ms) but shared state
```

| | Local Cache | Distributed Cache |
|--|--|--|
| Latency | ns–μs | 0.5–5ms |
| Consistency | Per-instance (stale between servers) | Shared (consistent across instances) |
| Size limit | JVM heap (GBs at most) | Multi-TB |
| Scaling | Limited to single process | Horizontally sharded |
| Failure | Process dies → cache lost | Redis cluster survives instance failure |

**Best practice**: L1/L2 layered caching: local cache (Caffeine, 30s TTL) in front of Redis (10min TTL). Serve from local on hit; check Redis on miss; query DB on Redis miss.

---

### Cache Stampede (Thundering Herd)

```
Scenario:
  - Popular item expires from cache simultaneously
  - 1000 requests arrive in the same millisecond
  - All get MISS → all 1000 go to DB → DB overloaded

Defense 1: Probabilistic Early Expiration
  Fetch item slightly before TTL with probability proportional to how close to TTL.
  Prevents all-at-once expiry.

  if (System.currentTimeMillis() > (ttlExpiry - random * beta * fetchTime)) {
      refresh();  // Stagger refreshes before stampede
  }

Defense 2: Mutex / Lock
  Only first request fetches from DB; others wait for lock and get cached result.
  Risk: if DB call takes long, all 1000 requests are blocked.

Defense 3: Stale-While-Revalidate
  Serve stale value immediately.
  One background thread fetches fresh value.
  Next requests get fresh value.
```

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **Redis** | In-memory data structure store (strings, hashes, lists, sets, sorted sets, streams); persistence optional; clustering; pub/sub; Lua scripting; atomic operations |
| **AWS ElastiCache for Redis** | Managed Redis; Multi-AZ replication, automatic failover, backups |
| **AWS ElastiCache for Memcached** | Simple key-value; multi-threaded (better CPU utilization); no persistence; no replication |
| **AWS DAX** | DynamoDB Accelerator — in-memory cache specific to DynamoDB; microsecond latency |
| **GCP Memorystore** | Managed Redis or Memcached on GCP |
| **Azure Cache for Redis** | Managed Redis on Azure |
| **Caffeine (Java)** | Best in-process cache for Java; near-optimal LRU via window TinyLFU policy; Spring Boot integration |
| **Guava Cache** | Older Java in-process cache; superseded by Caffeine for most use cases |
| **Ehcache** | Java in-process; can be distributed; JCache (JSR-107) compliant |

---

## 4. How to Build From Scratch

### In-Process LRU Cache (Java)

```java
// Build on LinkedHashMap — already has LRU behavior with accessOrder=true
public class LruCache<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;

    public LruCache(int capacity) {
        super(capacity, 0.75f, true);  // accessOrder = true
        this.capacity = capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;  // Evict when over capacity
    }

    // Thread-safe wrapper needed for concurrent use:
    public static <K, V> Map<K, V> threadSafe(int capacity) {
        return Collections.synchronizedMap(new LruCache<>(capacity));
    }
}
```

### Distributed Cache with Redis (Java + Spring Boot)

```java
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(10))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()));

        return RedisCacheManager.builder(factory)
            .cacheDefaults(config)
            .withCacheConfiguration("products",
                config.entryTtl(Duration.ofHours(1)))    // Longer TTL for products
            .withCacheConfiguration("prices",
                config.entryTtl(Duration.ofMinutes(1)))  // Short TTL for prices
            .build();
    }
}

// Usage
@Cacheable(value = "products", key = "#id")
public Product getProduct(Long id) { /* hits cache or DB */ }

@CachePut(value = "products", key = "#product.id")
public Product updateProduct(Product product) { /* updates both cache + DB */ }

@CacheEvict(value = "products", key = "#id")
public void deleteProduct(Long id) { /* removes from cache after delete */ }
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Cache stampede / thundering herd** | Popular TTL expires; all requests miss simultaneously | Probabilistic early expiration; mutex lock; stale-while-revalidate |
| **Cache penetration** | Queries for non-existent keys bypass cache (e.g., attack: query random IDs) | Cache null results with short TTL (60s); Bloom filter to reject invalid keys before DB |
| **Cache avalanche** | All keys expire at the same time (e.g., memcached restart) | Add jitter to TTL: `TTL = baseTTL + random(0, jitter)` so expirations are spread |
| **Stale reads after write** | Cache-aside: DB updated but cache not yet invalidated → reads stale value | Immediate cache invalidation/update on write; short TTL as safety net |
| **Cache key collision** | Two different objects hash to the same cache key | Include type prefix in key: `product:42`, `user:42` not just `42` |
| **Negative caching bypassed** | Cache null for non-existent keys but attacker uses new random IDs each time | Bloom filter at the entrance to check if key ever existed; rate limiting on cache miss path |
| **Memory pressure eviction** | Redis evicts entries before TTL due to `maxmemory` policy | Set appropriate `maxmemory-policy` (allkeys-lru); monitor memory pressure; size Redis appropriately |
| **Deserialization failures** | Cached Java object's class changed (new field/rename) → cached bytes can't deserialize | Use schema-evolution-safe format (JSON with `@class`); include version in cache key; flush old values on deploy |

---

## 6. Interview Tradeoff Q&A

**Q: What is the difference between cache-aside and read-through?**
> In cache-aside, the application manages cache population — it checks the cache, handles miss, queries the DB, and stores in cache. The cache is "dumb" — it just stores/retrieves. In read-through, the cache sits between application and DB — the application only talks to the cache; the cache transparently fetches from DB on miss. Read-through is cleaner code but requires a cache that supports cache loaders. Cache-aside is more flexible and lets you choose exactly what to cache and how. Both suffer the same cold-start problem (cache miss on first access).

**Q: How do you handle cache invalidation correctly?**
> The key insight is: you can't guarantee perfect consistency between cache and DB unless you use distributed transactions (almost never worth it). Practical strategies: (1) Write-through for critical consistency: update cache and DB in the same operation; (2) Write-through with TTL for eventual consistency: update DB, update cache, let TTL keep it fresh; (3) Event-driven invalidation: write to DB, publish event to event bus, consumer deletes/updates cache (decoupled but eventually consistent); (4) Cache busting: for static assets, change the URL on update (versioned filenames). The answer in interviews: describe the trade-off and choose based on your tolerance for staleness.

**Q: When should you use a local (in-process) cache vs Redis?**
> Local cache (Caffeine): nanosecond latency, no network, lives in JVM heap — good for hot, slowly-changing reference data (feature flags, config, country codes, user permission lookups). Problem: inconsistent between servers — if server A has stale data and server B has fresh data, users get different behavior depending on which server handles their request. Redis: slightly more latency (~1ms) but shared, consistent across all instances. Use Redis when: consistency matters, data is too large for heap, you need TTL with atomicity, pub/sub for invalidation. Use local cache as L1 in front of Redis to cut 90% of the Redis calls.

**Q: What is the thundering herd problem and how do you prevent it?**
> When a popular cached item expires, many concurrent requests simultaneously miss and all try to fetch from the database at once. This can overload the DB and cascade. Prevention: (1) Mutex-based locking: only one request fetches, others wait and share the result — but this serializes access; (2) Stale-while-revalidate: serve the stale (expired) value immediately to all concurrent requests; one async request fetches fresh data in background; (3) Probabilistic early expiration: slightly before TTL, start refreshing with a probability that increases as expiry approaches — prevents all entries from expiring simultaneously; (4) Jitter on TTL: don't set TTL=3600 for all items in a batch — add random(0,300) so they don't all expire together.

---

## 7. When NOT to Use Caching

- **Highly dynamic data with zero tolerance for staleness**: real-time stock prices in a trading system, inventory counts during flash sales. Serving stale stock data = oversell. Solution: either very short TTL (1–5s) with business acceptance of small staleness, or skip cache entirely and query a fast read replica.
- **Write-heavy workloads with low read-to-write ratio**: if data changes every second and each record is read once, maintaining cache coherence costs more than it saves.
- **Small datasets that fit in DB memory**: Postgres with a well-sized shared_buffers already keeps hot data in RAM — adding Redis in front adds another network hop with little benefit.
- **Security-sensitive personal data in shared caches**: user-specific medical records, financial transactions — if the cache key is wrong, user A sees user B's data. Use `Cache-Control: private` and serve from database or user-specific isolated store.
