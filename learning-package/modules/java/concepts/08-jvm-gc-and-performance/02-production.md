# JVM Memory, GC, and Performance — Production Use Cases and Debugging

---

## Incident 1: Latency Spike Every 15 Minutes (p99 = 500ms)

**Service:** Banking API. SLA: p99 < 100ms.

**Symptom:** Dashboard shows p99 latency spiking to 500ms at regular 15-minute intervals. Otherwise normal.

**Step 1: Correlate with GC**

```bash
# Enable GC logging (should already be on in prod)
-Xlog:gc*:file=gc.log:time,uptime,level,tags:filecount=10,filesize=100M

# Check for Full GC every 15 minutes
grep "Pause Full" gc.log
# Output: [15:00:00] GC(45) Pause Full 523ms
#         [15:15:00] GC(46) Pause Full 511ms
# Confirmed: Full GC is the culprit
```

**Step 2: Find the root cause**

```bash
# Is heap too small? Check heap utilization before Full GC
grep "Pause Young\|Pause Full" gc.log | tail -20
# Pattern: young gen fills every 1 min (high allocation rate)
# After 15 min, old gen fills → Full GC

# Profile allocation rate with jstat (every 5 sec for 1 minute)
jstat -gcutil <PID> 5000 12
# S0     S1     E      O      M     CCS    YGC     YGCT    FGC    FGCT
# 0.00  98.47  73.21  89.34  94.23  90.21   1243  47.234    44  23.234
# Old gen at 89% BEFORE Full GC → clearly filling fast
```

**Step 3: Find hot allocation path**

```bash
# JFR allocation profiling
jcmd <PID> JFR.start name=alloc duration=60s settings=profile filename=/tmp/alloc.jfr
# Open in JDK Mission Control → Memory → Allocations by method
# Found: XmlSerializer.serialize() allocating string fragments in tight loop
```

**Fix:**
```java
// Before: O(n) string concat in hot path
public String serialize(Order order) {
    String result = "";                        // allocation storm
    for (OrderItem item : order.getItems()) {
        result += item.toXml();                // new String each iteration
    }
    return result;
}

// After: reuse StringBuilder
public String serialize(Order order) {
    StringBuilder sb = new StringBuilder(1024);  // capacity hint
    for (OrderItem item : order.getItems()) {
        sb.append(item.toXml());               // in-place append
    }
    return sb.toString();                      // single allocation
}
```

**Result:** Allocation rate dropped 80%. Full GC from every 15 min → every 4 hours. p99 latency back to normal.

---

## Incident 2: Service Crashes After 48 Hours (OutOfMemoryError)

**Symptom:** `java.lang.OutOfMemoryError: Java heap space` every 48 hours on a notification service.

**Investigation:**

```bash
# Step 1: Confirm heap is growing without recovery
# jstat every 30 seconds for 10 minutes
jstat -gc <PID> 30000 20
# OC (old capacity) grows from 4GB to 10GB over 48 hours without decreasing

# Step 2: Dump heap at 2GB (early) and 10GB (late) for comparison
jmap -dump:live,format=b,file=heap-2gb.bin <PID>
# ... wait 24 hours ...
jmap -dump:live,format=b,file=heap-10gb.bin <PID>

# Step 3: Open both in Eclipse MAT
# Compare -> Found: com.example.NotificationService$events grew from 2K to 2M entries
```

**Root cause found in Eclipse MAT:**
```
"Java heap dominators":
  NotificationService → events (ArrayList) → NotificationHandler × 2M instances
  each handler holds userId, payload, retryCount
```

**Code:**
```java
public class NotificationService {
    // BUG: events list grows without bound. Failed retries are added back but never removed.
    private final List<NotificationHandler> events = new ArrayList<>();

    public void scheduleRetry(NotificationHandler handler) {
        handler.incrementRetry();
        events.add(handler);    // always added, never removed after success
    }
}
```

**Fix:**
```java
public class NotificationService {
    // Use bounded queue with eviction: discard oldest if full
    private final Deque<NotificationHandler> events = new ArrayDeque<>();
    private static final int MAX_PENDING = 100_000;

    public void scheduleRetry(NotificationHandler handler) {
        if (events.size() >= MAX_PENDING) {
            log.warn("Retry queue full, dropping oldest event");
            events.pollFirst();   // discard oldest
        }
        events.addLast(handler);
    }

    public void processCompleted(NotificationHandler handler) {
        events.remove(handler);   // remove on success
    }
}
```

---

## Monitoring in Production: Tools and Commands

### jstat — Real-Time GC Health Check

```bash
# One-liner health check (10 samples, 1 sec apart)
jstat -gc -h5 <PID> 1000 10

# Key columns:
# YGC  = young GC count
# FGC  = full GC count (should be rare)
# YGCT = total young GC time (seconds)
# FGCT = total full GC time (seconds)

# Healthy output: YGC/min is low, FGC barely increases
# Unhealthy: FGC rapidly growing = serious problem
```

### jmap — Heap Dump for Memory Leak Investigation

```bash
# Take heap dump (WARNING: pauses JVM while dumping)
jmap -dump:live,format=b,file=/tmp/heap.bin <PID>

# Analyze with Eclipse MAT (open source, free)
# Or jhsdb:
jhsdb jmap --pid <PID> --dumpfile /tmp/heap.bin

# In Eclipse MAT:
# 1. Open heap.bin
# 2. "Leak Suspects" report — auto-finds likely leaks
# 3. "Dominator Tree" — shows biggest retained objects
# 4. For each: right-click → "Path to GC Roots" (why is this NOT being GC'd?)
```

### JFR — Production-Safe Profiling (< 1% overhead)

```bash
# Start 60-second profile
jcmd <PID> JFR.start name=diagnosis duration=60s filename=/tmp/profile.jfr

# Dump if you need it earlier
jcmd <PID> JFR.dump name=diagnosis filename=/tmp/profile.jfr

# Stop
jcmd <PID> JFR.stop name=diagnosis

# Open .jfr in JDK Mission Control → look at:
# Memory → Allocation by Thread (find hot allocation paths)
# Threads → Lock Instances (find lock contention)
# JVM → GC (pause distribution by event type)
```

### Async-Profiler — Best Free CPU/Allocation Profiler

```bash
# Profile CPU for 30s, output flamegraph
./profiler.sh -d 30 -o flamegraph -f /tmp/cpu.html <PID>

# Profile allocation for 30s
./profiler.sh -d 30 -e alloc -o flamegraph -f /tmp/alloc.html <PID>
# Flamegraph height = % of time; wide bars = hot paths
```

---

## Common Memory Leak Patterns

### Pattern 1: Static Map Without Eviction

```java
// LEAK: grows forever
public class UserCache {
    private static final Map<String, User> cache = new HashMap<>();

    public void put(String key, User user) {
        cache.put(key, user);   // no eviction, grows forever
    }
}

// FIX: LRU with bounded size
public class UserCache {
    private static final int MAX = 10_000;
    private final Map<String, User> cache = new LinkedHashMap<String, User>(MAX) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, User> eldest) {
            return size() > MAX;    // auto-evict when full
        }
    };
}
```

### Pattern 2: ThreadLocal Not Cleaned in Thread Pool

```java
// LEAK: thread pool threads survive the request; ThreadLocal values stay
public class RequestFilter implements Filter {
    static final ThreadLocal<String> requestId = new ThreadLocal<>();

    @Override
    public void doFilter(Request req, Response res, FilterChain chain) {
        requestId.set(UUID.randomUUID().toString());
        chain.doFilter(req, res);         // forgot finally!
        // Thread returns to pool with requestId still set → memory leak
    }
}

// FIX: always remove in finally
@Override
public void doFilter(Request req, Response res, FilterChain chain) {
    requestId.set(UUID.randomUUID().toString());
    try {
        chain.doFilter(req, res);
    } finally {
        requestId.remove();   // critical: must clean up
    }
}
```

### Pattern 3: Listener Without Unsubscribe

```java
// FIX: use WeakReference so listener can be GC'd naturally
public class EventBus {
    private final List<WeakReference<Listener>> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(Listener l) {
        listeners.add(new WeakReference<>(l));
    }

    public void publish(Event event) {
        // Compact dead references while iterating
        listeners.removeIf(ref -> ref.get() == null);
        listeners.forEach(ref -> {
            Listener l = ref.get();
            if (l != null) l.onEvent(event);
        });
    }
}
```

---

## GC Tuning Decision Flow

```
Symptom: high p99 latency
    │
    ├─ Is it GC-related?
    │   grep "Pause Full" gc.log — do pauses align with latency spikes?
    │
    ├─ YES: Full GC too frequent
    │   ├─ Old gen filling too fast → reduce allocation rate (profile + fix)
    │   ├─ Heap too small → increase -Xmx
    │   └─ Wrong GC → switch to G1GC or ZGC
    │
    ├─ YES: Young GC too frequent
    │   └─ Allocation rate too high → profile with JFR, optimize hot allocations
    │
    └─ NO: Not GC
        ├─ Check locks: JFR Thread → Lock Instances
        └─ Check I/O: JFR → File I/O, Socket Reads
```

---

## Learn More
- [Eclipse Memory Analyzer (MAT)](https://www.eclipse.org/mat/)
- [Async-Profiler — GitHub](https://github.com/async-profiler/async-profiler)
- [GCEasy — Online GC Log Analyzer](https://gceasy.io)
- [Java Memory Leaks — Baeldung](https://www.baeldung.com/java-memory-leaks)
- [JFR Monitoring — Baeldung](https://www.baeldung.com/java-flight-recorder-monitoring)
- [Java Performance — Scott Oaks (book)](https://www.oreilly.com/library/view/java-performance-2nd/9781492056102/)
