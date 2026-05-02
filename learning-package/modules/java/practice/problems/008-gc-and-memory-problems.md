# GC and Memory Practice Problems

## Problem 1: Identify Memory Leaks

**Statement:**
Below is code from a web application that processes user requests. Identify all memory leak risks and explain why each is a leak.

```java
public class RequestProcessor {
    private static List<String> requestLog = new ArrayList<>();
    private static Map<String, Session> sessions = new HashMap<>();
    
    public void handleRequest(String userId, Request req) {
        Session session = new Session(userId);
        sessions.put(userId, session);  // 1
        
        String log = "Request: " + userId + " - " + req.getData();
        requestLog.add(log);  // 2
        
        process(session, req);
    }
    
    private void process(Session session, Request req) {
        final Consumer<String> handler = msg -> handleMessage(session, msg);
        messageQueue.subscribe(handler);  // 3
    }
}
```

**Interview Focus:**
1. Name each leak location (lines 1, 2, 3).
2. Explain why each is a leak (reference held indefinitely).
3. Propose a fix for each.

**Solution Outline:**
- Line 1: sessions map never evicts old sessions; grows indefinitely. Fix: use weak references or bounded cache.
- Line 2: requestLog never cleared; if thousands of requests/sec, memory fills. Fix: use circular buffer or clear periodically.
- Line 3: handler lambda captures session and is never unsubscribed. Next request on same thread sees wrong session (security issue) + leak. Fix: unsubscribe or use weak listener.

---

## Problem 2: Reduce Allocation Rate

**Statement:**
The code below processes 1M items per second. Profile shows 10M object allocations per second and young-generation GC every 100ms. Optimize to reduce allocations.

```java
public class ItemProcessor {
    public void process(List<Item> items) {
        for (Item item : items) {
            // Create wrapper for each item
            ItemWrapper wrapper = new ItemWrapper(item);
            String key = item.getId() + "-" + System.currentTimeMillis();
            Map<String, ItemWrapper> batch = new HashMap<>();
            batch.put(key, wrapper);
            
            // Create result object
            ProcessResult result = new ProcessResult();
            result.setStatus("pending");
            result.setWrapper(wrapper);
            
            sendAsync(result);
        }
    }
}
```

**Interview Focus:**
1. Identify wasteful allocations.
2. Propose reuse strategies.
3. Estimate allocation reduction (rough %).

**Solution Outline:**
```java
// Reuse wrapper and result; use object pools if needed
ItemWrapper wrapper = new ItemWrapper(null);
ProcessResult result = new ProcessResult();
long currentTime = System.currentTimeMillis();

for (Item item : items) {
    wrapper.setItem(item);  // reuse
    String key = item.getId() + "-" + currentTime;
    
    result.setStatus("pending");  // reuse
    result.setWrapper(wrapper);
    
    sendAsync(result);  // still reuses; caller gets reference
}
```
- Old: 3 allocations/item.
- New: 0 allocations/item (beyond the initial setup).
- Estimated reduction: 90%+ allocations, fewer GCs.

---

## Problem 3: Diagnose GC Symptoms

**Statement:**
A web service experiences:
1. Baseline: 1000 req/sec, p99 latency 50ms.
2. After 8 hours: p99 latency spikes to 1000ms, then recovers for 5 min, then spikes again (regular 5-min cycle).
3. After 24 hours: p99 latency stays at 500-1000ms constantly.

What is the likely issue? How would you investigate?

**Interview Focus:**
1. Describe suspected diagnosis.
2. Explain why latency is timed regularly.
3. Outline investigation steps.

**Solution Outline:**
- Suspected: old-generation GC pauses. Initially rare (8-hour cycle), then frequent (5-min cycle), then constant.
- Reason: allocation rate is high; old generation fills gradually over hours. When nearly full, full GC triggers every 5 min, causing 50-500ms pause.
- Investigation:
  1. Enable GC logging: `java -Xlog:gc*:file=gc.log ...`
  2. Correlate GC logs with latency spikes (should be near-simultaneous).
  3. If spikes coincide with Full GC events, diagnosis confirmed.
  4. Check heap usage with `jcmd PID GC.heap_dump` and analyze in Eclipse MAT for retention anomalies.

---

## Problem 4: Choose Collection Size

**Statement:**
You're building a cache for user sessions. Expect 10K active sessions with average size 50KB each. Sessions are accessed frequently but become inactive after 30 minutes.

1. How would you size the heap?
2. What collection type?
3. How to handle eviction?

**Interview Focus:**
1. Memory estimation.
2. Collection choice (HashMap vs LinkedHashMap vs other).
3. GC impact.

**Solution Outline:**
- Memory: 10K * 50KB = 500MB. Add 1.5GB for other objects, GC overhead. Total heap: 2-3GB.
- Collection: LinkedHashMap with LRU eviction policy.
- Eviction: remove entries older than 30 min OR oldest 20% when capacity reached (whichever first).
- GC impact: large heap means rare full GC, but when it occurs, pause is longer. Trade-off acceptable for session cache.

---

## Problem 5: ThreadLocal And Memory Leaks

**Statement:**
HTTP request handlers use ThreadLocal to store request context. Identify the leak and fix:

```java
public class RequestContext {
    private static ThreadLocal<RequestData> data = ThreadLocal.withInitial(() -> new RequestData());
    
    public static void handleRequest(HttpServletRequest req) {
        RequestData ctx = new RequestData(req.getUserId());
        data.set(ctx);
        
        try {
            doProcessing();
        } finally {
            // Forgot to remove!
        }
    }
}
```

**Interview Focus:**
1. Explain the leak and why it's dangerous.
2. Explain why it happens with thread pools.
3. Fix it.

**Solution Outline:**
- Leak: ThreadLocal never removed. When thread returns to pool, context persists.
- Danger: next request on same thread sees wrong context (security issue, information leak), plus memory leak.
- Fix:
  ```java
  finally {
      data.remove();  // critical!
  }
  ```
