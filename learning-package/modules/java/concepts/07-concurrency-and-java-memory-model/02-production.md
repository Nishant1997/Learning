# Concurrency and Java Memory Model — Production Use Cases and Debugging

---

## Real Production Incidents

### Incident 1: Race Condition in Order Counter (Banking)

**Symptom:** Daily report showed order count 23 less than actual orders processed.

```java
// BUG: non-atomic increment under concurrent load
public class DailyStats {
    private int orderCount = 0;   // 50 threads writing here concurrently

    public void recordOrder() {
        orderCount++;   // read-modify-write race condition
    }

    public int getOrderCount() { return orderCount; }
}
```

**Root cause:** 50 threads hitting `recordOrder()` simultaneously. With `count++` as 3 operations, updates are lost under contention.

**Fix:**
```java
private final AtomicInteger orderCount = new AtomicInteger(0);

public void recordOrder() {
    orderCount.incrementAndGet();   // atomic CAS — no lost updates
}

public int getOrderCount() { return orderCount.get(); }
```

**Production lesson:** Even primitive operations like `int++` require atomic treatment under concurrency.

---

### Incident 2: Deadlock in Payment Service (5-hour Outage)

**Symptom:** Service completely stopped processing. All threads stuck. Dashboard showed 0 requests/sec for 5 hours.

**Thread dump revealed:**
```
"payment-thread-1" BLOCKED on java.lang.Object@abc123 (AccountLock)
  waiting to lock java.lang.Object@def456 (InventoryLock)
  which is held by "inventory-thread-3"

"inventory-thread-3" BLOCKED on java.lang.Object@def456 (InventoryLock)
  waiting to lock java.lang.Object@abc123 (AccountLock)
  which is held by "payment-thread-1"
```

**Root cause:** Two service paths acquired the same two locks in different orders.

**Fix:** Consistent lock ordering — always acquire `AccountLock` before `InventoryLock`, everywhere.

```java
// Explicit ordering via a canonical order
public void processPaymentWithInventory(Account account, Inventory inventory) {
    // Always lock the one with lower ID first — canonical order
    Object first  = account.getId() < inventory.getId() ? account.getLock() : inventory.getLock();
    Object second = account.getId() < inventory.getId() ? inventory.getLock() : account.getLock();

    synchronized (first) {
        synchronized (second) {
            // safe: consistent ordering prevents deadlock
        }
    }
}
```

---

### Incident 2 Continued: How to Detect Deadlock

```bash
# Generate thread dump
jcmd <PID> Thread.print > thread-dump.txt

# OR send SIGQUIT (Unix)
kill -3 <PID>

# Java VisualVM / JDK Mission Control also shows deadlocks visually
# Look for threads in BLOCKED state mutually waiting on each other
```

---

### Incident 3: ConcurrentModificationException in Production

**Symptom:** Random `java.util.ConcurrentModificationException` in a notification service. Not reproducible in testing.

```java
// BUG: one thread iterating, another thread adding
private List<Listener> listeners = new ArrayList<>();

public void notifyAll(Event event) {
    for (Listener l : listeners) {      // iterating
        l.onEvent(event);
    }
}

public void registerListener(Listener l) {
    listeners.add(l);   // concurrent modification!
}
```

**Fix:**

```java
// Option 1: CopyOnWriteArrayList — perfect for read-heavy, rare-write listener lists
private List<Listener> listeners = new CopyOnWriteArrayList<>();
// Iterators work on snapshot — adding while iterating is safe

// Option 2: synchronized block
private final List<Listener> listeners = new ArrayList<>();

public void notifyAll(Event event) {
    List<Listener> snapshot;
    synchronized (this) {
        snapshot = new ArrayList<>(listeners);   // copy under lock
    }
    snapshot.forEach(l -> l.onEvent(event));    // iterate outside lock
}
```

---

## Diagnosing Concurrency Issues

### Step 1: Thread Dump — See What All Threads Are Doing Right Now

```bash
jcmd <PID> Thread.print

# Key thread states to look for:
# BLOCKED    — waiting on a synchronized lock (potential deadlock or contention)
# WAITING    — in Object.wait(), Thread.join(), CountDownLatch.await()
# TIMED_WAITING — in Thread.sleep() or wait(timeout)
# RUNNABLE   — executing (or runnable)
```

### Step 2: JFR — Lock Contention Profiling

```bash
# Start recording
jcmd <PID> JFR.start name=contention duration=60s filename=/tmp/contention.jfr

# Open in JDK Mission Control → Threads → Lock Instances
# Shows: which lock, how many times blocked, average wait time
```

### Step 3: Look for the Pattern

```
BLOCKED + mutual dependency → deadlock
BLOCKED + one lock + many threads → lock contention (bottleneck)
WAITING + many threads → slow consumer (queue problem)
```

---

## Thread Pool Design in Production

### Wrong: Unbounded Queue

```java
// BUG: unbounded queue — if consumers are slow, queue grows to OOM
ExecutorService pool = Executors.newFixedThreadPool(10);
for (Request req : incoming) {
    pool.submit(() -> process(req));  // queue grows without limit!
}
```

### Right: Bounded Queue With Explicit Rejection Policy

```java
ExecutorService pool = new ThreadPoolExecutor(
    10,                                         // core threads
    20,                                         // max threads
    60, TimeUnit.SECONDS,                       // keep-alive for extra threads
    new LinkedBlockingQueue<>(1000),            // bounded queue
    new ThreadPoolExecutor.CallerRunsPolicy()   // if full: caller processes it (backpressure)
);
```

**Rejection policies:**
- `AbortPolicy` (default): throws `RejectedExecutionException`
- `CallerRunsPolicy`: caller's thread processes the task — natural backpressure
- `DiscardPolicy`: silently drops the task — dangerous
- `DiscardOldestPolicy`: drops the oldest queued task — use very carefully

---

## Virtual Threads (Java 21) — When to Use

```java
// Virtual threads: lightweight, millions can exist, blocked I/O doesn't block OS thread
// Perfect for: I/O-bound services, server request handling

try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (Request req : requests) {
        executor.submit(() -> handleRequest(req));   // each request gets a virtual thread
    }
}
// Blocked I/O yields the virtual thread, OS thread continues with others
// No need for reactive/async code for simple request handling
```

Virtual threads do NOT help with CPU-bound work — they're not parallel. Use platform threads for CPU-heavy computation.

---

## Learn More
- [Java Concurrency in Practice — Brian Goetz](https://jcip.net/)
- [Thread Dump Analysis — Baeldung](https://www.baeldung.com/java-thread-dump)
- [JVM Thread States — Baeldung](https://www.baeldung.com/java-thread-lifecycle)
- [Virtual Threads — JEP 444](https://openjdk.org/jeps/444)
- [ReentrantLock vs synchronized — Baeldung](https://www.baeldung.com/java-synchronized)
