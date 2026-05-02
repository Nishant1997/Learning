# Problems: JVM, GC, and Performance

## Problem 1 (Easy): Interpret GC Log

**Type:** Fundamentals

**Problem Statement:**
Given this GC log snippet:

```
[1.234s][info][gc,start] GC(10) Pause Young (G1 Evacuation Pause)
[1.245s][info][gc] GC(10) Young: 2048M->512M(4096M)
[1.245s][info][gc] GC(10) Garbage Collection Time: 11ms
```

Answer:
1. How much memory was reclaimed in young generation?
2. Is 11ms pause acceptable for a web service?
3. What does "Evacuation Pause" mean?

---

## Problem 2 (Medium): Heap Sizing from Requirements

**Type:** Production Issue

**Problem Statement:**
Your service has these SLAs:
- 10k requests/second sustained
- Each request allocates ~100 KB in heap
- GC pause target: <50ms (p99)
- Target throughput: 99.9% (no major GC during handling)

Questions:
1. Estimate heap size needed
2. Young gen vs Old gen ratio
3. GC algorithm choice (G1 vs ZGC)
4. Verify using allocation rate calculation

---

## Problem 3 (Medium): Find Memory Leak in HeapDump

**Type:** Production Debugging

**Problem Statement:**
Your service's heap grows to 8GB over 8 hours:

```
Time 0h:  1.2 GB
Time 4h:  3.5 GB
Time 8h:  8.0 GB (OOM crash)
```

GC logs show:
- Young GC frequency: normal
- Full GC frequency: normal
- Old gen not reclaimed

Steps:
1. Explain what's happening (memory leak confirmed)
2. Use jcmd to dump heap
3. Open in Eclipse MAT
4. Find largest objects in retained set
5. Identify the leak (e.g., static cache, circular references)

---

## Problem 4 (Hard): GC Pause Time Investigation

**Type:** Production Incident

**Problem Statement:**
Your latency metrics show:

```
p50: 10ms
p99: 50ms
p99.9: 3000ms ← SPIKE!
```

Correlation with timeline:
- Spikes happen every 5 minutes
- Spike duration: ~200-300ms

GC logs show:
```
[15:00:05] Young GC: 10ms, 512M -> 256M
[15:00:10] Young GC: 11ms, 512M -> 256M
[15:00:15] Young GC: 12ms, 512M -> 256M
[15:05:00] Full GC: 250ms, 7500M -> 3200M ← Matches spike!
```

Questions:
1. Why is Full GC occurring?
2. What triggers it (allocation rate, old gen pressure)?
3. Design solution to prevent Major GC

---

## Problem 5 (Hard): Allocation Path Profiling

**Type:** Performance Optimization

**Problem Statement:**
Your service spends 40% CPU on GC. You suspect unnecessary allocations.

Requirements:
1. Use Java Flight Recorder (JFR) to find hot allocation path
2. Identify allocation site using flame graph
3. Optimize one allocation (e.g., reuse buffer, StringBuilder)

```java
// Example: Find this allocation hotspot
public String buildReport(List<Data> items) {
    String result = "";
    for (Data d : items) {
        result += d.toString() + "\n";  // ← Creates N new String objects!
    }
    return result;
}

// Optimized:
StringBuilder sb = new StringBuilder();
for (Data d : items) {
    sb.append(d).append("\n");
}
return sb.toString();
```

---

## Problem 6 (Hard): Implement Custom Memory-Efficient Cache

**Type:** System Design

**Problem Statement:**
Design a bounded cache with soft reference cleanup:

Requirements:
- Max 100MB heap space
- Evict LRU when near limit
- Use SoftReferences for flexible memory
- Monitor pressure

```java
public class MemoryEfficientCache<K, V> {
    private final Map<K, SoftReference<V>> cache = new ConcurrentHashMap<>();
    private final long maxMemory;  // 100MB
    private final LinkedHashMap<K, V> lru;  // track access order
    
    public void put(K key, V value) {
        // Estimate size
        long size = estimateSize(value);
        if (estimateTotalMemory() + size > maxMemory) {
            evictLRU();
        }
        cache.put(key, new SoftReference<>(value));
    }
    
    public V get(K key) {
        SoftReference<V> ref = cache.get(key);
        if (ref == null) return null;
        V value = ref.get();  // May be null if GC collected
        if (value == null) {
            cache.remove(key);  // Stale entry
        }
        return value;
    }
}
```

Questions:
1. When do SoftReferences get collected?
2. Why not WeakReferences?
3. How to estimate memory usage?

---

## Problem 7 (Medium): Thread Local Memory Leak

**Type:** Catch-the-Bug

**Problem Statement:**
This code leaks memory in container environments:

```java
class RequestHandler {
    private static final ThreadLocal<Connection> connection = 
        ThreadLocal.withInitial(() -> new Connection(...));
    
    public void handleRequest() {
        Connection conn = connection.get();  // Holds reference
        // ... use connection ...
    }
}

// Container reuses thread pool
// Thread lives forever, holding connection reference
// If container restarts, connection never closed
```

Fix:
1. Explain the leak mechanism
2. Implement try-finally cleanup
3. Use ThreadLocal.remove()

---

## Solutions Checklist

- [ ] GC tuning parameters justified
- [ ] Memory leak root cause identified (not just symptom)
- [ ] Allocation optimization shown impact
- [ ] Pause time analysis understood
- [ ] ThreadLocal cleanup guaranteed
- [ ] Custom memory cache respects bounds
