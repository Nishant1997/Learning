# Problem: Memory Leak from Static Collection

**Category:** Memory & GC | **Difficulty:** Hard

## Real Scenario
Your service's heap grows 500MB every month. After 2 months: OOM crash during peak traffic.

```java
public class UserCache {
    private static final Map<String, UserData> cache = new HashMap<>();
    // ↑ Static means never eligible for GC
}
```

## Problem Statement
Root cause analysis and solution design:
1. **Identify:** How does static collection cause leak?
2. **Scale:** At what user count does OOM occur?
3. **Fix:** Implement bounded cache with eviction

## Constraints
- 10k new users/day
- Each user data: 50KB
- Heap: 4GB
- OOM threshold: 90% usage

## Topics It Touches
- Java GC behavior
- Heap memory management
- Collection lifecycle
- Static field implications

## Concepts & Algorithms
- **Static = Class-level scope**: Never GC'd (class unloads only if ClassLoader dies)
- **WeakReferences**: Auto-evict when memory pressure
- **LRU eviction**: Bounded cache with max size
- **Memory estimation**: Calculate growth rate

## Problem Analysis

**Growth calculation:**
```
10,000 users/day × 50KB = 500MB/day
After 30 days: 15GB (exceeds 4GB heap)
After 2 months: OOM crash during peak (highest memory usage)
```

**Why not GC'd:**
```
Heap references:
  GC Root (Class Static Fields)
    ↓
  cache: Map<String, UserData>
    ↓
  1M UserData objects
```

Unreachable code:
```java
// Even if this class is never used, static field lives forever
UserCache.cache.clear();  // Must be explicit
```

## Solutions Ranked

**1. Bounded LRU Cache (Best)**
```java
public class BoundedUserCache {
    private static final int MAX_SIZE = 10000;
    private static final Map<String, UserData> cache = 
        new LinkedHashMap<String, UserData>(MAX_SIZE, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry eldest) {
                return size() > MAX_SIZE;
            }
        };
}

// Heap: capped at 500MB (10k × 50KB)
```

**2. WeakReferences (Alternative)**
```java
private static final Map<String, WeakReference<UserData>> cache = new HashMap<>();

// When memory pressure increases, GC collects UserData objects
// WeakReferences become null
```

**3. Caching Library (Recommended)**
```java
Cache<String, UserData> cache = CacheBuilder.newBuilder()
    .maximumSize(10000)
    .expireAfterWrite(24, TimeUnit.HOURS)
    .build(
        new CacheLoader<String, UserData>() {
            public UserData load(String key) {
                return loadFromDB(key);
            }
        });
```

## Detection

**Heap Dump Analysis:**
```
1. Kill process, get heap dump
2. Open in Eclipse MAT
3. Search for "HashMap"
4. Find path to GC roots
5. If path shows Static field: confirmed leak
```

**GC Logging:**
```
-XX:+PrintGCDetails -XX:+PrintGCDateStamps

If Full GC happens frequently and heap recovers minimally:
  Sign of uncollectable memory (leak)
```

## Complexity Analysis
| Approach | Memory | Scalability |
|----------|--------|------------|
| Unbounded static | O(users) = OOM | Fails |
| Bounded LRU | O(limit) = 500MB | Good |
| WeakReferences | O(available_heap) | Unpredictable |
| Cache library | O(limit) | Excellent |

## Follow-up Questions
1. How to handle TTL (expire old entries)?
2. How to efficiently remove evicted entry from DB sync?
3. Multi-instance sync: cache invalidation across servers?
