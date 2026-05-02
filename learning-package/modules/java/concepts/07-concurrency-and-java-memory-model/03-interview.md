# Concurrency and Java Memory Model — Interview Questions

---

## Level 1: Junior (0–2 years)

---

**Q1: What is a race condition?**

A race condition occurs when two or more threads access shared data concurrently and the final result depends on the unpredictable scheduling order of the threads.

Example: `count++` is not atomic — it's a read, increment, and write. If two threads both read `0`, both increment to `1`, and both write `1`, one increment is lost.

---

**Q2: What does `synchronized` do?**

The `synchronized` keyword ensures mutual exclusion: only one thread can hold the lock on an object at a time. It also provides visibility — changes made inside a synchronized block are visible to the next thread that acquires the same lock.

```java
synchronized (this) {
    count++;   // safe: only one thread in here at a time
}
```

---

**Q3: What is the difference between `synchronized` and `volatile`?**

- `volatile` guarantees **visibility** — a write to a `volatile` variable is immediately visible to all threads. But it does NOT guarantee atomicity.
- `synchronized` guarantees both **visibility** and **atomicity** (mutual exclusion).

Use `volatile` only for simple flags (`boolean running = false; → running = true`). Never use `volatile` for compound operations like `count++`.

---

**Q4: What does `AtomicInteger` do?**

`AtomicInteger` provides thread-safe integer operations using Compare-And-Swap (CAS) hardware instructions — no locking needed.

```java
AtomicInteger count = new AtomicInteger(0);
count.incrementAndGet();   // atomic, lock-free
```

---

**Q5: What happens if you call `start()` on a thread twice?**

It throws `IllegalThreadStateException`. A thread can only be started once. After it finishes, it cannot be restarted.

---

## Level 2: Mid-Level (2–5 years)

---

**Q1: What is a deadlock and how do you prevent one?**

Deadlock: Thread A holds Lock 1, waits for Lock 2. Thread B holds Lock 2, waits for Lock 1. Both are blocked forever.

Prevention strategies:
1. **Consistent lock ordering** — always acquire locks in the same canonical order
2. **Use tryLock with timeout** — `reentrantLock.tryLock(100, TimeUnit.MILLISECONDS)` can give up
3. **Avoid nested locks** — if you must nest, document and enforce order

---

**Q2: What is `CountDownLatch` and when would you use it?**

`CountDownLatch` allows one or more threads to wait until a set of operations in other threads completes.

```java
CountDownLatch latch = new CountDownLatch(3);  // wait for 3 services
executor.submit(() -> { startServiceA(); latch.countDown(); });
executor.submit(() -> { startServiceB(); latch.countDown(); });
executor.submit(() -> { startServiceC(); latch.countDown(); });
latch.await();   // main thread waits here until count = 0
```

Use it for: service startup coordination, parallel task completion, test synchronization.

---

**Q3: How does `ConcurrentHashMap` differ from `Collections.synchronizedMap(new HashMap())`?**

`Collections.synchronizedMap()` wraps every method with a single global lock — only one thread can read or write at a time.

`ConcurrentHashMap` uses lock striping (Java 8+: CAS + per-bucket locking) — multiple threads can read and write to different parts of the map simultaneously. Much better throughput under contention.

---

**Q4: What's the difference between a thread pool's core size and max size?**

- **Core size**: threads kept alive even when idle
- **Max size**: maximum threads allowed when the queue is full
- When task queue is full, new threads are spun up to max size
- If max reached and queue still full, the rejection policy fires

---

**Q5: What is a `ThreadLocal` and what problem does it solve?**

`ThreadLocal` gives each thread its own isolated copy of a variable — no sharing, no synchronization needed.

Classic use: HTTP request context (user ID, correlation IDs), database connections per thread, SimpleDateFormat (which is not thread-safe).

```java
ThreadLocal<String> requestId = new ThreadLocal<>();
requestId.set("req-123");   // each thread has its own value
requestId.get();            // always returns the calling thread's value
requestId.remove();         // critical: clean up or memory leaks in thread pools
```

---

## Level 3: Senior (5–8 years)

---

**Q1: Explain the Java Memory Model's happens-before relationship.**

The JMM defines when one thread's writes are guaranteed to be visible to another thread's reads. Happens-before rules:
1. **Monitor lock**: unlock of a lock happens-before every subsequent lock of the same lock
2. **volatile write**: write to volatile field happens-before every subsequent read of that field
3. **Thread start**: `Thread.start()` happens-before any action in the started thread
4. **Thread join**: any action in thread T happens-before `T.join()` returns
5. **Transitivity**: if A hb B and B hb C, then A hb C

Without a happens-before edge, the JVM may reorder writes or keep them in CPU cache — reads may see stale data.

---

**Q2: When would you use ReentrantLock over synchronized?**

Use `ReentrantLock` when you need features beyond `synchronized`:
- **`tryLock(timeout)`** — try to acquire lock with timeout (avoids deadlock timeout)
- **`lockInterruptibly()`** — can be interrupted while waiting for a lock
- **`newCondition()`** — multiple wait sets per lock (producer-consumer with separate empty/full conditions)
- **Fairness** — `new ReentrantLock(true)` grants lock to longest-waiting thread (prevents starvation)

For simple mutual exclusion, `synchronized` is preferred — simpler code, same performance.

---

**Q3: How do you investigate a deadlock in production?**

1. `jcmd <PID> Thread.print` or `kill -3 <PID>` to get a thread dump
2. Look for threads in `BLOCKED` state mutually referencing each other's locks
3. JVM often prints "Found 1 deadlock" at the bottom of the thread dump with full chain
4. Identify the code paths that acquired the locks in reverse order
5. Fix: consistent lock ordering, or replace with `ReentrantLock.tryLock()` with timeout

---

**Q4: Explain CAS (Compare-And-Swap). What is ABA problem?**

CAS: hardware instruction that sets a value atomically only if current value equals expected. Used in `AtomicInteger`, `AtomicReference`, `ConcurrentHashMap`.

ABA problem: Thread 1 reads value A. Thread 2 changes A→B→A. Thread 1's CAS succeeds even though value changed. This can corrupt state in reference-based structures.

Fix: `AtomicStampedReference` adds a version stamp alongside the value so A→B→A is distinguishable.

---

**Q5: You have a service that processes 10,000 tasks/sec but your thread pool only has 50 threads. What metrics and configuration do you tune?**

Metrics to check:
- Queue depth (growing unbounded = underpowered)
- Thread pool active count (constantly at max = need more threads)
- Task wait time in queue (>100ms = throughput problem)
- CPU utilization (low CPU + high wait = I/O bound → more threads safe)

For I/O-bound tasks: more threads are safe (threads block on I/O, not burning CPU).
For CPU-bound: threads ≈ core count to avoid context switching overhead.

---

## Level 4: Staff / Principal (8+ years)

---

**Q1: Design a rate limiter that handles 10,000 requests/sec across 100 threads safely.**

Token bucket implementation:

```java
public class RateLimiter {
    private final int maxTokens;
    private final int refillPerSec;
    private final AtomicInteger tokens;
    private volatile long lastRefillNanos;

    public RateLimiter(int maxTokens, int refillPerSec) {
        this.maxTokens = maxTokens;
        this.refillPerSec = refillPerSec;
        this.tokens = new AtomicInteger(maxTokens);
        this.lastRefillNanos = System.nanoTime();
    }

    public boolean tryAcquire() {
        refill();
        // CAS loop: decrement if > 0
        while (true) {
            int current = tokens.get();
            if (current <= 0) return false;
            if (tokens.compareAndSet(current, current - 1)) return true;
        }
    }

    private void refill() {
        long now = System.nanoTime();
        long elapsed = now - lastRefillNanos;
        int newTokens = (int)(elapsed * refillPerSec / 1_000_000_000L);
        if (newTokens > 0) {
            tokens.getAndUpdate(t -> Math.min(maxTokens, t + newTokens));
            lastRefillNanos = now;
        }
    }
}
```

Key design decisions: lock-free CAS for the acquire path, volatile for the refill timestamp.

---

**Q2: What are actor models and how do they compare to thread pools for concurrency?**

Thread pool (shared mutable state model): threads share data, synchronization prevents races.

Actor model (message passing model): each actor is single-threaded, communicates only by sending immutable messages. No shared state → no races. Used in Akka, Erlang.

Trade-offs:
- Actors: simpler reasoning, natural backpressure, location transparency → distributed systems
- Thread pools: better for existing Java code, lower overhead for tight computation, harder to reason about

---

**Q3: How would you profile which locks are causing latency in a production JVM?**

JFR with lock profiling:
```bash
jcmd <PID> JFR.start name=locks duration=60s filename=/tmp/locks.jfr
# Open in JDK Mission Control → Thread → Lock Instances
```

Shows: most-contended locks, blocked thread count, average blocked duration. Lets you find the exact class and line.

Also: async-profiler with `-e lock` option for wall-clock lock sampling.

---

**Q4: A microservice has been running fine for 6 months and suddenly starts having OutOfMemory errors related to threads. What do you investigate?**

Thread leak: threads being created but never terminating.

Investigation:
1. `jcmd <PID> Thread.print | grep -c Thread` — how many threads exist?
2. Look for threads stuck in `WAITING` or `TIMED_WAITING` that won't terminate
3. Check `ExecutorService` not being shut down properly (thread pool threads survive)
4. Check `ThreadLocal` values not being cleaned up (leaking via thread pool reuse)
5. Grep codebase for `new Thread(` — are all threads controlled by a pool?

---

**Q5: Explain structured concurrency (Java 21) and why it matters.**

Classic problem with `ExecutorService`: if one subtask fails, other subtasks continue wasting resources. Cancellation is manual.

Structured concurrency (`StructuredTaskScope`):
```java
try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
    var user = scope.fork(() -> fetchUser(id));
    var orders = scope.fork(() -> fetchOrders(id));
    scope.join();           // wait for both
    scope.throwIfFailed();  // if either failed, throw
    return new UserView(user.get(), orders.get());
}
// Scope exits: all subtasks either finished or cancelled automatically
```

Benefits: lifetime of subtasks is clearly scoped, automatic cancellation, no orphaned threads.

---

## Level 5: Distinguished Engineer

---

**Q1: How does the JVM's memory model interact with modern CPU architectures, and what guarantees does the x86 TSO model provide that weaker architectures (ARM) do not?**

x86 uses Total Store Order (TSO): every store is visible to all other cores in program order. Reads may happen before earlier writes to different addresses, but stores are globally ordered. This means `volatile` writes on x86 have no extra hardware cost — the architecture already provides the ordering.

ARM uses a weaker memory model: stores may be reordered aggressively. A `volatile` write on ARM requires `stlr` (store-release) instruction; a `volatile` read requires `ldar` (load-acquire). These are expensive.

Practical implication: code with subtle concurrency bugs often only manifests on ARM-based hardware (AWS Graviton, Apple Silicon M-series). Code that passes all tests on x86 may silently corrupt data on ARM. This is why the JMM must be specified in terms of happens-before, not hardware behavior.

---

**Q2: Design a publish-subscribe event bus that needs to handle 1M events/sec with guaranteed in-order delivery per topic and low latency. Discuss the architecture.**

High-performance event bus requirements:
1. **Lock-free ring buffer per topic** (LMAX Disruptor pattern): pre-allocate ring buffer, producers claim sequence with CAS, consumers track their own sequence pointer
2. **No garbage**: pre-allocate event objects, overwrite in-place — no GC pressure
3. **CPU pinning**: pin publisher and consumer threads to dedicated cores to eliminate context switching
4. **Memory barriers**: `Unsafe.putOrderedLong` for sequence publication (cheaper than volatile write)
5. **Batching**: consumers process sequences in batches — amortize overhead

The key insight: traditional `BlockingQueue` designs use locks and `Object.notify()` which has kernel overhead. Disruptor-style designs use pure spin loops on memory barriers — latency orders of magnitude lower for high-frequency events.

---

**Q3: When does lock-free programming make things worse, not better?**

Lock-free algorithms use CAS, which means:
- Under high contention: CAS retries create "livelock" — threads spin burning CPU
- Cache coherence traffic: every CAS causes cache line invalidation across all cores — worse than a coarse lock for very high thread counts
- Memory reclamation: lock-free data structures need hazard pointers or epoch-based reclamation (no GC analog — Java mostly avoids this pitfall, but it's why many lock-free structures are hard to implement safely in C++)
- Correctness complexity: ABA problem, memory ordering mistakes are subtle and hardware-dependent

Rule of thumb: `ConcurrentHashMap` at 4–8 threads outperforms a synchronized HashMap. At 64 threads all writing the same hot key, a striped lock or segmented data structure wins over pure lock-free CAS.

---

**Q4: Your team is proposing to use virtual threads (Java 21 Project Loom) for a high-throughput calculation engine. What are the risks?**

Virtual threads are designed for I/O-bound work. For CPU-bound calculation:
1. Virtual threads mount onto carrier (OS) threads. If all virtual threads are CPU-spinning, you have as many running threads as carrier threads — same as before.
2. Pinning: `synchronized` blocks pin a virtual thread to its carrier thread until unlocked. A CPU-bound loop inside `synchronized` blocks an OS thread completely.
3. No performance benefit for pure computation — virtual threads only help when threads are waiting (blocked I/O, sleep, lock contention).
4. Debugging: stack traces show virtual thread IDs — tooling is still maturing.

Recommendation: for CPU-bound engines, use a `ForkJoinPool` with work-stealing or a fixed thread pool sized to CPU core count. Virtual threads are the right choice for the request-handling layer (HTTP connections, DB calls), not computation.

---

**Q5: How would you design a system that must provide exactly-once processing guarantees across distributed microservices, despite network partitions and node failures?**

"Exactly once" across distributed services is inherently impossible without coordination — but it can be simulated:

1. **Idempotency keys**: Every requested operation carries a client-generated UUID. Servers record processed keys in a durable store (Redis with TTL, DB). On retry, duplicate detection short-circuits.

2. **The dual-write problem**: Writing to DB + publishing to Kafka in the same transaction is impossible — one will fail. Solution: **Transactional Outbox Pattern** — write event to same DB transaction as business data, separate relay service reads outbox and publishes to Kafka.

3. **Kafka exactly-once**: Enable `enable.idempotence=true` and transactional producer. Consumer checks offset committed before acknowledging — re-delivered messages are filtered by idempotency store.

4. **Saga pattern**: For multi-service operations, each step is idempotent, each has a compensating transaction. Use a saga coordinator with `ExecutorService` to orchestrate steps, record saga state durably.

The key insight: "exactly once" is really "at-least-once delivery + idempotent consumers." The concurrency challenge is making the idempotency check + processing atomic — use database unique constraints on the idempotency key as the distributed semaphore.
