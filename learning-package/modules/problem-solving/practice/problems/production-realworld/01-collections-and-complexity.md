# Production & Real-World Problems: Collections and Complexity

## Problem 1 (Medium): Optimize Trending Topics Discovery

**Real Scenario:** Twitter/X trending feed

Your service processes 10k tweets/second. Every 5 minutes, you need to find top 20 trending hashtags for a region.

```java
List<Tweet> tweets;  // 10k/sec * 300s = 3M tweets per window

public List<String> getTrendingTopics(List<Tweet> tweets, int k) {
    // Find top K hashtags by frequency
    // Optimize for memory and speed
}
```

**Challenges:**
1. **Memory**: 3M tweets, each with ~100 hashtags = 300M hashtag occurrences
2. **Time**: Must compute in < 10 seconds for real-time display
3. **Updates**: New tweets arrive constantly, need incremental updates

**Questions:**
1. Use streaming algorithm (online) or batch?
2. Hash map for counts vs specialized data structure?
3. How to handle skewed distributions (few hashtags popular)?

**Production Context:** 
Facebook had to redesign trending because naive frequency counting was OOMing during viral events.

---

## Problem 2 (Hard): Design In-Memory Cache with Memory Pressure

**Real Scenario:** Redis alternative for application-level caching

Your service has a 2GB cache. As items are added, when threshold is crossed, evict LRU items to stay under limit.

```java
public class MemoryAwareCache<K, V> {
    private long maxMemory;      // 2GB
    private ConcurrentHashMap<K, V> data;
    private LinkedHashMap<K, Long> accessOrder;  // track LRU
    
    public void put(K key, V value) {
        long size = estimateSize(value);
        if (currentMemory + size > maxMemory) {
            evictLRU();
        }
        data.put(key, value);
    }
}
```

**Real Issues:**
1. **Memory estimation**: How to know if 1000 strings vs 1000 objects take more space?
2. **Eviction speed**: Evicting 1M items when memory pressure is high
3. **Contention**: Multiple threads reading/writing, cache hits compete with eviction

**Production Story:**
PayPal's cache layer started causing GC pauses when evicting 500MB at once. Solution: batch eviction + async cleanup.

---

## Problem 3 (Medium): Find Duplicate Records (Deduplication)

**Real Scenario:** Data warehouse deduplication

Your ETL pipeline ingests 1B records/day. Some records are exact duplicates, some near-duplicates.

```java
public List<Record> deduplicateRecords(Iterator<Record> records) {
    // Stream 1B records
    // Emit deduplicated stream
    // Cannot fit all in memory
}
```

**Challenges:**
1. **Scale**: 1B records, 1GB heap
2. **Exactness**: Exact match vs fuzzy matching (same user, different timestamp)
3. **Late arrivals**: Duplicate might arrive days later

**Questions:**
1. Hash set for exact duplicates: memory efficient?
2. Bloom filter for approximate dedup?
3. How to handle edge cases (deleted records)?

**Production Story:**
LinkedIn's data pipeline had duplicate handling bugs that propagated to ML models, causing recommendations to be skewed.

---

## Problem 4 (Hard): Query Latency Due to Collection Size

**Real Scenario:** N+1 query problem in a webshop

```java
// Naive code:
public List<Order> getUserOrders(String userId) {
    List<Order> orders = db.query("SELECT * FROM orders");
    for (Order o : orders) {
        o.setItems(db.query("SELECT * FROM items WHERE orderId = ?", o.id));  
        // 1000 orders = 1000 DB queries! (N+1)
    }
    return orders;
}

// At 10k req/sec, this becomes 10k * 1000 = 10M DB queries/sec
```

**Symptoms:**
- p99 latency: 5 seconds (users see timeout)
- DB CPU: 95%
- Connection pool: exhausted

**Questions:**
1. How to diagnose N+1 from logs?
2. Solution: batch queries vs JOIN?
3. Trade-off: Memory (fetch all items) vs DB load (1000 queries)?

**Production Story:**
Amazon's shopping cart service degraded during Prime Day due to N+1 when adding personalization recommendations.

---

## Problem 5 (Hard): Memory Leak from Collection Holding References

**Real Scenario:** Cache never evicts old entries

```java
public class UserCache {
    private static Map<String, User> cache = new HashMap<>();  // ← Static = never GC'd
    
    public void addUser(String id, User user) {
        cache.put(id, user);  // Every user cached forever
    }
}

// After 1 year: 100M users in cache = 100GB memory = OOM
```

**Questions:**
1. Identify the leak: static collection
2. How long before OOM at 100k new users/day?
3. Fix: bounded cache with eviction policy

**Production Story:**
Uber's cache layer had a memory leak where old location data was never evicted, causing service restarts daily at 3 AM UTC (when heap usage peaked).

---

## Problem 6 (Medium): Optimize Collection Operations Under Load

**Real Scenario:** Batch processing under SLA

Your batch job must process 100k events in 2 seconds. Currently takes 8 seconds.

```java
public void processBatch(List<Event> events) {
    Set<String> seen = new HashSet<>();
    
    for (Event e : events) {
        if (seen.contains(e.id)) continue;  // ← HashSet lookup
        seen.add(e.id);
        
        List<String> tags = e.getTags();
        for (String tag : tags) {
            db.insert(tag);  // ← N iterations → N DB writes
        }
    }
}

// Problem: HashSet lookup + DB writes dominate
```

**Questions:**
1. Profile: is it HashSet or DB writes?
2. Batch the DB writes?
3. Choose appropriate collection (ArrayList vs LinkedList)?

**Optimization:**
Batch 1000 inserts in one SQL statement → 8 seconds to 0.5 seconds.

---

## Solutions Checklist

- [ ] Root cause of performance issue identified
- [ ] Collection choice justified for workload
- [ ] Memory implications calculated
- [ ] Production constraints acknowledged
- [ ] Trade-offs (speed vs memory) discussed
- [ ] Scaling tested to 10x load
