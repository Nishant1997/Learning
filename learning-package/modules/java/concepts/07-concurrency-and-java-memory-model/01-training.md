# Concurrency and Java Memory Model — Training

## Why This Matters

Concurrency bugs are the hardest to reproduce, hardest to diagnose, and most expensive to fix. They appear under load, disappear under observation, and can cause data corruption that's noticed only months later. Getting concurrency right requires understanding the Java Memory Model, not just knowing which classes exist.

---

## The Core Problem: Shared Mutable State

```java
// Two threads incrementing a shared counter — looks fine, isn't
public class Counter {
    private int count = 0;   // shared mutable state

    public void increment() {
        count++;   // NOT atomic! This is: read count, add 1, write count
    }
}

// Thread 1: reads count=5        Thread 2: reads count=5
// Thread 1: computes 5+1=6       Thread 2: computes 5+1=6
// Thread 1: writes count=6       Thread 2: writes count=6
// Expected: 7. Actual: 6. Lost update!
```

The root cause: `count++` is three operations (read, modify, write). Another thread can interleave between any two.

---

## Java Memory Model — Happens-Before

The JMM defines when one thread's write is visible to another thread's read.

**Without happens-before:** Each thread may work from its own cache copy. Thread A writes `flag = true`. Thread B may never see this update.

```java
// Visibility bug: Thread B may loop forever because it never sees flag = true
private boolean flag = false;

Thread threadA = new Thread(() -> flag = true);   // sets flag
Thread threadB = new Thread(() -> {
    while (!flag) {}  // may spin forever — JIT may cache flag in register
    System.out.println("Done");
});
```

**Happens-before guarantees in Java:**
1. A write to a `volatile` variable happens-before every subsequent read of it
2. Releasing a `synchronized` lock happens-before acquiring the same lock next
3. Thread start happens-before all actions in the started thread
4. All actions in a thread happen-before `Thread.join()` returns

---

## Synchronization Primitives

### synchronized — Mutual Exclusion + Visibility

```java
public class SafeCounter {
    private int count = 0;

    public synchronized void increment() {
        count++;   // only one thread at a time; write visible on release
    }

    public synchronized int get() {
        return count;   // reads synchronized to ensure fresh value
    }
}

// Synchronized on a specific lock object (finer-grained)
private final Object lock = new Object();
public void process() {
    synchronized (lock) {
        // only holds lock for this critical section, not the whole object
    }
}
```

---

### volatile — Visibility Only, No Atomicity

```java
private volatile boolean shutdownRequested = false;

public void requestShutdown() {
    shutdownRequested = true;   // write immediately visible to all threads
}

public void runLoop() {
    while (!shutdownRequested) {  // always reads fresh value from main memory
        doWork();
    }
}

// WRONG: volatile is NOT sufficient for compound operations
private volatile int count = 0;
count++;   // still a race! read-modify-write is not atomic even with volatile
```

Use `volatile` only for single-variable flags and status indicators that are written by one thread and read by others.

---

### AtomicInteger / AtomicReference — Lock-Free Atomics

```java
private final AtomicInteger count = new AtomicInteger(0);

public void increment() {
    count.incrementAndGet();   // atomic read-modify-write, no lock
}

public int get() { return count.get(); }

// Compare-and-swap: only update if current value matches expected
AtomicReference<Status> status = new AtomicReference<>(Status.IDLE);
boolean changed = status.compareAndSet(Status.IDLE, Status.RUNNING);
if (changed) {
    // only this thread transitioned from IDLE → RUNNING
}
```

Atomic classes use CPU-level CAS (Compare-And-Swap) instructions — faster than synchronized for simple operations.

---

### ReentrantLock — Explicit Lock With Timeout and Fairness

```java
private final ReentrantLock lock = new ReentrantLock();

public void update() {
    lock.lock();
    try {
        // critical section
    } finally {
        lock.unlock();   // MUST be in finally — else lock is held forever if exception thrown
    }
}

// Timed lock acquisition — avoid deadlock
if (lock.tryLock(100, TimeUnit.MILLISECONDS)) {
    try {
        // got it
    } finally {
        lock.unlock();
    }
} else {
    // timeout — handle the case
}
```

---

### CountDownLatch — Wait for N Events

```java
int workers = 5;
CountDownLatch latch = new CountDownLatch(workers);

for (int i = 0; i < workers; i++) {
    executor.submit(() -> {
        try {
            doWork();
        } finally {
            latch.countDown();  // signal completion
        }
    });
}

latch.await();  // blocks until countDown() called workers times
// All 5 workers are done here
```

---

### Semaphore — Limit Concurrent Access

```java
// Allow max 3 simultaneous connections to a resource
Semaphore semaphore = new Semaphore(3);

public void accessResource() throws InterruptedException {
    semaphore.acquire();  // blocks if 3 threads already inside
    try {
        // use the resource
    } finally {
        semaphore.release();
    }
}
```

---

## Concurrent Collections

| Need | Class | Why |
|---|---|---|
| Thread-safe map | `ConcurrentHashMap` | Segment locking; concurrent reads/writes |
| Thread-safe sorted map | `ConcurrentSkipListMap` | Lock-free; O(log n) |
| Producer-consumer queue | `LinkedBlockingQueue` | Blocks producer/consumer appropriately |
| Thread-safe list (read-heavy) | `CopyOnWriteArrayList` | Snapshot on write; zero-lock reads |

```java
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
map.put("key", 1);
map.computeIfAbsent("key2", k -> 0);  // atomic check-and-put
map.merge("key", 1, Integer::sum);     // atomic read-modify-write
```

---

## Deadlocks

```java
// Classic deadlock: Thread 1 holds A, wants B. Thread 2 holds B, wants A.
Object lockA = new Object();
Object lockB = new Object();

Thread t1 = new Thread(() -> {
    synchronized (lockA) {
        Thread.sleep(10);
        synchronized (lockB) { ... }  // waiting for lockB held by t2
    }
});

Thread t2 = new Thread(() -> {
    synchronized (lockB) {
        synchronized (lockA) { ... }  // waiting for lockA held by t1
    }
});
```

**Prevention:**
1. **Consistent lock ordering** — always acquire A before B, never the reverse
2. **Timeout-based locking** — use `tryLock(timeout)` to detect and recover
3. **Reduce lock scope** — hold locks for the shortest time possible

---

## Learn More
- [Java Memory Model — Brian Goetz (Author of JCIP)](https://www.javaspecialists.eu/archive/Issue215-How-do-you-safely-share-objects-between-threads.html)
- [Java Concurrency in Practice — Brian Goetz (essential book)](https://jcip.net/)
- [Baeldung Concurrency Guide](https://www.baeldung.com/java-concurrency)
- [AtomicInteger — Oracle Docs](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html)
- [VirtualThreads in Java 21 — Oracle](https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html)
