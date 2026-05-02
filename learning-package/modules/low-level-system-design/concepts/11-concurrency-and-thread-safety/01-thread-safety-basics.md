# Concurrency and Thread Safety

## 1. What It Is and Why It Matters

Concurrent code introduces race conditions, deadlocks, visibility bugs, and lost updates.
LLD must define thread ownership and mutation rules.

## 2. How It Works

Core rules:
- Prefer immutability.
- Minimize shared mutable state.
- Protect critical sections with correct synchronization primitives.

```text
No shared mutable state -> easiest correctness
Shared state -> lock/atomic/CAS + clear invariants
```

## 3. Common Approaches

- Synchronized blocks for simple critical sections.
- ReentrantLock for advanced lock control.
- Atomic classes for lock-free counters.
- ExecutorService for bounded task execution.

## 4. Build From Scratch (Java Sketch)

```java
public final class InventoryCounter {
    private final ConcurrentHashMap<String, AtomicInteger> stock = new ConcurrentHashMap<>();

    public boolean reserve(String sku, int qty) {
        AtomicInteger current = stock.computeIfAbsent(sku, s -> new AtomicInteger(0));
        while (true) {
            int available = current.get();
            if (available < qty) return false;
            if (current.compareAndSet(available, available - qty)) return true;
        }
    }
}
```

## 5. Edge Cases and Failure Modes

- Double-checked locking implemented incorrectly.
- Lock ordering violations causing deadlocks.
- Unbounded thread pools causing resource exhaustion.

## 6. Interview Tradeoff Q and A

Q: Lock vs lock-free?
A: Lock-free improves throughput in some workloads but raises complexity; lock-based code is often simpler and safer.

## 7. When Not To Use

- Avoid custom concurrency primitives unless standard JDK primitives cannot satisfy constraints.
