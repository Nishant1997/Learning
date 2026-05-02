# JVM Memory, GC, and Performance — Training

---

## Why This Matters

Performance tuning without JVM understanding leads to wrong diagnosis and wasted effort. Teams often blame the database or network when the real culprit is unchecked object allocation or GC pause spikes. This section teaches you to reason about memory behavior systematically.

---

## Part 1: JVM Runtime Memory Areas

### The Heap — Where All Objects Live

```
Heap Structure:
┌─────────────────────────────────────────────────────────┐
│  Young Generation (~25% of heap)                        │
│  ┌─────────────┐ ┌─────────────┐ ┌────────────────────┐ │
│  │   Eden      │ │ Survivor 0  │ │    Survivor 1      │ │
│  └─────────────┘ └─────────────┘ └────────────────────┘ │
│  Old Generation (~75% of heap)                          │
│  ┌─────────────────────────────────────────────────────┐ │
│  │ Long-lived objects live here                        │ │
│  └─────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
```

**Young Generation:** New objects are allocated in Eden. When Eden fills, a Young GC runs — objects that survive are moved to a Survivor space. Objects that survive enough GC cycles are promoted to Old Gen.

**Old Generation:** Long-lived objects. GC is rare but expensive when it does happen.

**Why generational?** The Weak Generational Hypothesis: 90%+ of objects die within milliseconds of creation (request handlers, temp buffers, loop variables). Scanning only the young generation is fast and effective.

### Other JVM Memory Areas

```
Per-thread:
┌──────────┐
│  Stack   │  Method call frames + local primitives.
│          │  Freed automatically when method returns.
│          │  No GC needed — instant, deterministic.
└──────────┘

Shared:
┌──────────┐
│Metaspace │  Class metadata (Java 8+). Replaces PermGen.
│          │  Auto-sized: grows as classes load.
│          │  Bottleneck only when dynamically loading thousands of classes.
└──────────┘

┌──────────┐
│Code Cache│  JIT-compiled native machine code.
│          │  If full → JIT stops compiling → performance degrades.
└──────────┘
```

---

## Part 2: How Garbage Collection Works

### Reachability: The Core Rule

An object is eligible for collection when **no reference chain from a GC root reaches it**.

**GC Roots:**
- Live local variables in thread stacks
- Static fields in loaded classes
- JNI references

```java
// reachability example
String s = new String("hello");  // s is GC root (local variable)
s = null;                        // now "hello" string is unreachable → eligible for GC
```

### The Memory Leak Trap

```java
// LEAK: listener holds references, can never be GC'd
public class EventBus {
    private final List<Listener> listeners = new ArrayList<>();

    public void subscribe(Listener l) {
        listeners.add(l);    // EventBus → listeners → Listener → 10MB buffer
    }
    // No unsubscribe! Every subscriber stays alive forever.
}
```

Even though you no longer care about the listener, GC cannot collect it because the `EventBus` still holds a reference. Adding 100 listeners = 1GB potentially leaked.

---

## Part 3: GC Algorithms — When to Use Each

### The Fundamental Trade-off

| Goal | Description | Conflicts With |
|------|-------------|----------------|
| Low pause time | GC runs concurrently, pauses are short | Requires more CPU |
| High throughput | Minimize GC overhead, do it rarely | Longer pauses |
| Small heap footprint | Collect aggressively | Both of the above |

---

### Serial GC

- Single GC thread; pauses ALL application threads
- Use case: embedded systems, 1 CPU core, heap <100MB
- Enable: `-XX:+UseSerialGC`

---

### Parallel GC

- Multiple GC threads; still pauses all threads but scans faster
- Use case: batch processing (nightly ETL, data pipelines) where pauses are acceptable
- Enable: `-XX:+UseParallelGC`

```bash
# Example: 1M records/day batch job
java -XX:+UseParallelGC -Xms8G -Xmx8G myapp.jar
```

---

### G1GC (Java 9+ default)

- Divides heap into ~2MB regions
- Targets predictable pause times (`-XX:MaxGCPauseMillis=100`)
- Prioritizes regions with most garbage first ("Garbage First")
- Use case: large heaps (4GB+), latency-sensitive services (APIs, web backends)

```bash
# API server with p99 <100ms SLA
java -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -Xms8G -Xmx16G myapp.jar
```

**What MaxGCPauseMillis does:** G1 tries to stay within this budget. It adjusts region sizes and collection frequency. It's a soft target, not a hard guarantee.

---

### ZGC (Java 11+, production-ready in Java 21)

- Concurrent GC: application threads keep running during collection
- Pause times typically <1ms, even with multi-TB heaps
- Uses ~10-15% more CPU
- Use case: ultra-low latency (financial trading, real-time bidding), very large heaps

```bash
# Real-time bidding system, 512GB heap, p99 <10ms
java -XX:+UseZGC -XX:ConcGCThreads=4 myapp.jar
```

---

### Shenandoah (Java 12+)

- Similar to ZGC; concurrent marking and compaction
- Pause times <10ms
- Use case: alternative to ZGC, same profile, sometimes chosen for GraalVM compatibility

```bash
java -XX:+UseShenandoahGC myapp.jar
```

---

### GC Selection Quick Reference

| Workload | Recommended GC | Reasoning |
|----------|---------------|-----------|
| Batch ETL | Parallel GC | Max throughput, pauses OK |
| REST API backend | G1GC | Predictable p99 latency |
| Payment processing | G1GC or ZGC | Meets strict SLA |
| HFT / real-time bidding | ZGC | <1ms pause requirement |
| Legacy embedded | Serial GC | Single core, tiny heap |

---

## Part 4: Generation Sizing and JVM Flags

```bash
# Core heap flags
-Xms4G           # Initial heap size (recommend = Xmx to avoid resizing)
-Xmx8G           # Maximum heap size

# Fine-tuning generational ratio (optional)
-XX:NewRatio=2   # Old gen = 2x young gen (default)

# G1GC pause target
-XX:MaxGCPauseMillis=100

# GC thread count
-XX:ParallelGCThreads=8    # threads during stop-the-world
-XX:ConcGCThreads=4        # concurrent GC threads (G1/ZGC)

# Always enable GC logging in production
-Xlog:gc*:file=gc.log:time,uptime,level,tags:filecount=10,filesize=100M
```

### Sizing for a 16GB Server

```
Data in heap:        6GB
Young gen (25%):     ~3GB
Old gen (75%):       ~9GB  (needs room for promotions)
Metaspace:           512MB
Code cache:          256MB
Thread stacks:       ~2GB (2000 threads × 1MB)
OS overhead:         ~2GB
Total recommended:   14GB heap  (leave 2GB for OS)

Command:
java -Xms10G -Xmx14G -XX:+UseG1GC -XX:MaxGCPauseMillis=100 myapp.jar
```

---

## Part 5: The Allocation Rate Problem

Allocation rate is how quickly your code creates objects. High allocation rate → frequent GC.

```
Low allocation rate (100MB/min):
  Young gen fills every 10 minutes
  Young GC pause: 20ms every 10 min
  Total pause/hour: 120ms  ← acceptable

High allocation rate (1GB/min):
  Young gen fills every 1 minute
  Young GC pause: 20ms every minute
  Total pause/hour: 1200ms ← user impact at p99
  After hours: old gen fills → Full GC pause up to 2 seconds!
```

**The trap:** Each individual GC pause looks acceptable, but it's the frequency that causes user-visible latency degradation.

---

## Learn More
- [GC Tuning Guide — Oracle](https://docs.oracle.com/en/java/javase/21/gctuning/toc.htm)
- [JVM Garbage Collectors — Baeldung](https://www.baeldung.com/jvm-garbage-collectors)
- [ZGC Guide — Oracle](https://docs.oracle.com/en/java/javase/21/gctuning/z-garbage-collector.html)
- [G1GC Deep Dive — Oracle](https://docs.oracle.com/en/java/javase/21/gctuning/garbage-first-g1-garbage-collector1.html)
- [Stack vs Heap — Baeldung](https://www.baeldung.com/java-stack-heap)
