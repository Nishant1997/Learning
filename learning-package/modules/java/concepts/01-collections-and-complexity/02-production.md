# Collections and Complexity — Production Use Cases and Debugging

## Real-World Scenarios Where Collection Choice Matters

---

### Scenario 1: Deduplication Service (O(n²) to O(n))

**Problem:** An event pipeline receiving 10M events/day needs to deduplicate by event ID within a 5-minute window.

**Wrong approach:**
```java
// List.contains() is O(n) — total cost O(n²)
List<String> seen = new ArrayList<>();
for (Event e : incoming) {
    if (!seen.contains(e.getId())) {  // O(n) scan every time
        seen.add(e.getId());
        process(e);
    }
}
// At 10K events: 10K × 10K/2 = 50M comparisons
// Full 5-min window reprocessing grinds to a halt
```

**Fix:**
```java
// HashSet.contains() is O(1)
Set<String> seen = new HashSet<>();
for (Event e : incoming) {
    if (seen.add(e.getId())) {   // add() returns false if already present
        process(e);
    }
}
// At 10K events: 10K × O(1) = 10K operations — 5000x faster
```

**Production addition:** expire old IDs after 5 minutes using a `LinkedHashMap` with TTL eviction or a dedicated cache like Caffeine.

---

### Scenario 2: Frequency Counter and Top-K (Analytics Dashboard)

**Problem:** Process logs and return the top 10 most frequent error codes in a stream of 1M entries.

```java
// Step 1: count frequencies in O(n)
Map<String, Integer> freq = new HashMap<>();
for (String code : codes) {
    freq.merge(code, 1, Integer::sum);  // cleaner than getOrDefault
}

// Step 2: find top K in O(n log K) using min-heap of size K
int k = 10;
PriorityQueue<Map.Entry<String, Integer>> topK =
    new PriorityQueue<>(Comparator.comparingInt(Map.Entry::getValue));

for (Map.Entry<String, Integer> entry : freq.entrySet()) {
    topK.offer(entry);
    if (topK.size() > k) {
        topK.poll();    // remove min (least frequent)
    }
}

// Total: O(n) + O(n log K) = O(n log K), far cheaper than O(n log n) full sort
```

**Why not sort the whole map?** Sorting 100K unique codes to find top 10 is O(n log n). Heap is O(n log 10) = O(n). For n=100K, that's roughly 10x faster.

---

### Scenario 3: LRU Cache — LinkedHashMap vs Custom

**Problem:** Cache 1000 most recently used user sessions.

```java
// Built-in LRU using LinkedHashMap (access-order mode)
public class LRUCache<K, V> {
    private final int capacity;
    private final Map<K, V> cache;

    public LRUCache(int capacity) {
        this.capacity = capacity;
        // accessOrder=true: moves entry to end on get/put
        this.cache = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > capacity;  // evict LRU when over capacity
            }
        };
    }

    public synchronized V get(K key) {
        return cache.getOrDefault(key, null);
    }

    public synchronized void put(K key, V value) {
        cache.put(key, value);
    }
}
```

**Real impact:** A session service caching 1M requests/hour saw 40% reduction in database load after introducing LRU caching. Without the LRU eviction, `HashMap` would grow unboundedly and cause OOM.

---

### Scenario 4: Interval Scheduling with TreeMap

**Problem:** A calendar service needs to find if a new meeting slot is free.

```java
// TreeMap for efficient range and floor/ceiling queries
TreeMap<LocalTime, LocalTime> meetings = new TreeMap<>();
// key=start, value=end

public boolean isAvailable(LocalTime start, LocalTime end) {
    // Check if any meeting overlaps [start, end)
    Map.Entry<LocalTime, LocalTime> prev = meetings.floorEntry(start);
    if (prev != null && prev.getValue().isAfter(start)) {
        return false;  // existing meeting overlaps from the left
    }
    Map.Entry<LocalTime, LocalTime> next = meetings.ceilingEntry(start);
    if (next != null && next.getKey().isBefore(end)) {
        return false;  // new meeting would overlap next meeting
    }
    return true;
}
```

Using `HashMap` here would require a full O(n) scan for every availability check. `TreeMap.floorEntry` gives the answer in O(log n).

---

## Debugging Collection Problems in Production

### Problem: Memory Leak — Static Collection Growing Forever

**Symptom:** Heap grows monotonically over hours; `jmap` shows `HashMap` as largest object.

```java
// BUG: static cache, never evicted
public class RequestCache {
    private static final Map<String, Response> cache = new HashMap<>();
    
    public static void cache(String url, Response r) {
        cache.put(url, r);  // grows forever!
    }
}
```

**How to investigate:**
```bash
# Step 1: dump heap
jmap -dump:live,format=b,file=heap-$(date +%s).bin <PID>

# Step 2: open in Eclipse MAT
# → Find largest retained objects
# → Right-click HashMap → "Show retention" → traces back to static field
```

**Fix:** Bounded cache with eviction:
```java
private static final Map<String, Response> cache =
    Collections.synchronizedMap(new LinkedHashMap<>(500, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry e) { return size() > 500; }
    });
```

---

### Problem: HashMap Concurrent Modification Exception

**Symptom:** `java.util.ConcurrentModificationException` under load, even though "each thread has its own map."

**Root cause:** The map is not actually per-thread — it's shared via a field, or two operations on one thread modify it during iteration.

```java
// BUG: iterating and modifying simultaneously
Map<String, Integer> map = new HashMap<>();
for (String key : map.keySet()) {
    if (shouldRemove(key)) {
        map.remove(key);    // ConcurrentModificationException!
    }
}

// FIX 1: use iterator remove
Iterator<Map.Entry<String, Integer>> it = map.entrySet().iterator();
while (it.hasNext()) {
    if (shouldRemove(it.next().getKey())) {
        it.remove();    // safe!
    }
}

// FIX 2: removeIf (Java 8+)
map.entrySet().removeIf(e -> shouldRemove(e.getKey()));
```

---

### Problem: ConcurrentHashMap computeIfAbsent Deadlock (Java 8 Bug)

**Symptom:** Thread hangs indefinitely inside `ConcurrentHashMap.computeIfAbsent`. Heap dump shows threads stuck in `ConcurrentHashMap`.

**Root Cause (Java 8 bug, fixed in Java 11):**
```java
// DEADLOCK in Java 8: nested computeIfAbsent on same key
ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
map.computeIfAbsent("key", k -> {
    return map.computeIfAbsent("key", k2 -> "value");  // deadlock!
});

// Fix: upgrade to Java 11+, or restructure to avoid recursion
```

---

### Problem: Slow HashMap Due to Poor hashCode

**Symptom:** HashMap operations that should be O(1) are taking 10ms+ under load.

**Cause:** All keys hash to the same bucket — O(n) scan per operation.

```java
// BAD: all instances return same hashCode
class MyKey {
    private String data;
    
    @Override
    public int hashCode() { return 42; }    // or: return data.length()
    // Every key goes to bucket 42! O(n) per operation.
}

// GOOD: use Objects.hash() or explicitly mix bits
@Override
public int hashCode() {
    return Objects.hash(field1, field2, field3);  // spreads well
}
```

**How to detect:** JFR `MethodProfiling` event shows `HashMap.getEntry()` taking up CPU. Or `jmap -histo` shows HashMap with much higher memory than expected.

---

## Production Best Practices

### Size Collections Where Possible
```java
// Don't let HashMap rehash repeatedly
// Rehash happens at 75% capacity, doubles array size — O(n)
Map<String, Value> map = new HashMap<>(expectedSize * 2);  // pre-size appropriately
```

### Prefer ConcurrentHashMap Over Synchronized
```java
// Bad: coarse lock, one thread at a time
Map<String, V> map = Collections.synchronizedMap(new HashMap<>());

// Better: segment locks, multiple writers in parallel
Map<String, V> map = new ConcurrentHashMap<>();
```

### Use computeIfAbsent for Nested Maps
```java
// Tedious and error-prone
Map<String, List<String>> grouped = new HashMap<>();
if (!grouped.containsKey(key)) {
    grouped.put(key, new ArrayList<>());
}
grouped.get(key).add(value);

// Clean
Map<String, List<String>> grouped = new HashMap<>();
grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
```

---

## Learn More
- [Java Collections Cheat Sheet — Baeldung](https://www.baeldung.com/java-collections-complexity)
- [ConcurrentHashMap Guide — Baeldung](https://www.baeldung.com/java-concurrent-map)
- [LRU Cache with LinkedHashMap — Baeldung](https://www.baeldung.com/java-lru-cache)
- [Java profiling with async-profiler](https://github.com/async-profiler/async-profiler)
