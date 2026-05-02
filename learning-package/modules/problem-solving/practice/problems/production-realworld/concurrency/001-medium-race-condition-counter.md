# Problem: Race Condition in Counter

**Category:** Concurrency | **Difficulty:** Medium

## Real Scenario
Your payment service counts processed transactions in real-time. Final count is consistently 5-10% lower than expected.

```java
public class TransactionCounter {
    private long processed = 0;
    
    public void recordTransaction() {
        processed++;  // ← Race condition!
    }
    
    public long getCount() {
        return processed;
    }
}

// 100 threads, each increments 1000 times
// Expected: 100,000
// Actual: 95,000 (missing ~5%)
```

## Problem Statement
1. **Explain:** Why do we lose counts?
2. **Fix:** Three different thread-safe solutions
3. **Trade-offs:** Performance & complexity

## Constraints
- 1000 transactions/second
- 50 concurrent processors
- Latency critical: each processor < 1ms

## Topics It Touches
- Java Memory Model
- Atomic operations
- Synchronization mechanisms
- Performance vs correctness

## Concepts & Algorithms
- **Race condition**: Non-atomic read-modify-write
- **Atomicity**: All-or-nothing operation
- **Happens-before**: Memory visibility guarantee
- **Lock-free programming**: AtomicInteger

## Problem Mechanics

**Why increment fails:**
```
Thread A: read processed (0)
Thread B: read processed (0)  ← Both see same value!
Thread A: increment to 1, write
Thread B: increment to 1, write  ← Overwrites A's result!

Result: 1 instead of 2
```

## Solutions (Ranked by Performance)

**1. AtomicLong (BEST)**
```java
AtomicLong processed = new AtomicLong(0);

public void recordTransaction() {
    processed.incrementAndGet();  // Lock-free, atomic
}
```
- No blocking, highest throughput
- CAS (Compare-And-Swap) under hood

**2. Synchronized**
```java
public synchronized void recordTransaction() {
    processed++;
}
```
- Simple but blocking
- Only 1 thread increments at a time (bottleneck)

**3. ReentrantReadWriteLock**
```java
private ReadWriteLock lock = new ReentrantReadWriteLock();
private long processed = 0;

public void recordTransaction() {
    lock.writeLock().lock();
    try {
        processed++;
    } finally {
        lock.writeLock().unlock();
    }
}
```
- Overkill for this scenario (no reads)
- More overhead than synchronized

## Complexity Analysis
| Solution | Throughput | Blocking | Complexity |
|----------|-----------|----------|-----------|
| AtomicLong | 100k+/s | No | Low |
| Synchronized | 50k/s | Yes | Low |
| RWLock | 40k/s | Yes | High |

## Detection

**Benchmark:**
```java
// Single threaded
Throughput: 50M increments/sec ✓

// 50 threads
Throughput: 5M increments/sec (10x drop)
// Expected: only 2-3x drop due to overhead

// Actual count vs expected
If count < expected * 0.95: race condition suspected
```

## Follow-up Questions
1. How to measure how many increments were lost?
2. What if you need to read count frequently?
3. LongAdder for extremely high contention?
