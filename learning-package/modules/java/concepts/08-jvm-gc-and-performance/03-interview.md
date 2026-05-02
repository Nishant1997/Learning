# JVM Memory, GC, and Performance — Interview Questions

---

## Level 1: Junior (0–2 years)

---

**Q1: What is the heap and what lives there?**

The heap is the region of JVM memory where all objects are allocated. Every time you write `new SomeClass()`, the object lives on the heap. The heap is managed by garbage collection — the JVM automatically frees objects that are no longer reachable.

The stack, by contrast, holds method call frames and local primitive variables. Stack memory is freed automatically when a method returns, with no GC needed.

---

**Q2: What does garbage collection do?**

Garbage collection automatically frees heap memory occupied by objects that are no longer reachable from any GC root (live local variables, static fields). The JVM periodically scans heap, identifies unreachable objects, and frees their memory so it can be reused.

---

**Q3: What is a GC pause?**

During most garbage collection phases, all application threads must stop ("stop-the-world") so the GC can safely scan and move objects. This period is called a GC pause. During the pause, your service stops processing requests — which shows up as latency spikes.

---

**Q4: What is the young generation vs old generation?**

The heap is split into:
- **Young generation**: where new objects are allocated. GC here runs frequently (every few seconds) but is fast (20–50ms).
- **Old generation**: where long-lived objects live. GC here is rare but expensive (100ms–several seconds).

The split is based on the generational hypothesis: 90%+ of objects die young (within milliseconds). By scanning only the young region frequently, GC avoids wasting time on the large old region most of the time.

---

**Q5: How would you increase heap size for a Java program?**

```bash
# -Xms: initial heap size, -Xmx: maximum heap size
java -Xms2G -Xmx8G myapp.jar

# Production tip: set Xms = Xmx to avoid heap resizing at runtime
java -Xms8G -Xmx8G -XX:+UseG1GC myapp.jar
```

---

## Level 2: Mid-Level (2–5 years)

---

**Q1: What's the difference between Young GC and Full GC?**

**Young GC** (or minor GC):
- Scans only the young generation (~25% of heap)
- Fast: typically 10–50ms
- Happens frequently (every few seconds under normal load)

**Full GC** (or major GC):
- Scans the entire heap
- Slow: typically 100ms to several seconds
- Happens rarely for healthy apps
- When Full GC runs frequently → serious problem (OOM approaching or memory leak)

---

**Q2: What causes a memory leak in Java?**

Java has GC, so the most common misconception is "Java doesn't have leaks." But leaks happen when objects remain reachable even though the application no longer needs them.

Common causes:
1. **Static collections that grow**: `static Map<K,V>` with no eviction — references stay forever
2. **Listeners not unsubscribed**: event bus holds references; listeners are never freed
3. **ThreadLocal not cleaned**: in thread pool, `threadLocal.set()` without `remove()` — value outlives the request

---

**Q3: What is G1GC and why is it the default in Java 9+?**

G1GC (Garbage-First Garbage Collector) divides the heap into many small regions (~2MB each). Instead of scanning the entire young or old generation, it prioritizes regions with the most garbage — hence "Garbage First."

Key advantages:
- **Predictable pause times**: honors a `MaxGCPauseMillis` soft target
- **Scales to large heaps**: doesn't get catastrophically worse as heap grows
- **Avoids long Full GC**: incremental collection keeps old gen from suddenly filling up

```bash
java -XX:+UseG1GC -XX:MaxGCPauseMillis=200 myapp.jar
```

---

**Q4: How would you diagnose if a service's latency spikes are caused by GC?**

1. Enable GC logging: `-Xlog:gc*:file=gc.log:time,uptime,level,tags`
2. Correlate GC pause timestamps with your latency spike timestamps (from APM dashboard)
3. If they align: GC is the culprit
4. Check `grep "Pause Full" gc.log` — Full GC should be rare for a healthy service

---

**Q5: What is `jstat` and what does `FGC` mean in its output?**

`jstat` is a JDK command-line tool that polls a running JVM for GC statistics in real time.

```bash
jstat -gc <pid> 1000    # output every second
```

`FGC` = Full GC count. This should increase rarely (maybe once every few hours). If it's increasing every minute, you have serious memory pressure — likely a leak or undersized heap.

---

## Level 3: Senior (5–8 years)

---

**Q1: Your service's p99 latency jumped from 50ms to 500ms every 30 seconds. Describe your investigation.**

1. **Check GC logs**: `grep "Pause" gc.log` — if 500ms pauses coincide with latency spikes, GC is the cause
2. **Identify GC type**: Full GC? YOung GC? Full GC every 30 sec = old gen filling too fast
3. **Find allocation root cause**: `jcmd JFR.start` with allocation profiling, open in JDK Mission Control → Allocations by method
4. **Likely fix**: hot code path creating too many objects (String concatenation, serialization, etc.) → optimize to reduce allocation rate
5. **Validate**: run with fix, monitor GC logs for 30 minutes
6. **If not GC**: check lock contention (`JFR → Lock Instances`) or I/O stall

---

**Q2: Walk through diagnosing a memory leak in production.**

1. **Confirm it's a leak**: `jstat -gc <PID> 30000` — if old generation (OC) grows monotonically and never recovers after Full GC, it's a leak
2. **Take heap dumps**: early (2GB) and late (8GB) using `jmap -dump:live,format=b,file=heap.bin <PID>`
3. **Compare in Eclipse MAT**: "Compare Snapshots" shows which classes grew most
4. **Find the retention chain**: in MAT, right-click biggest retained object → "Path to GC Roots" — shows exactly what is holding it alive
5. **Fix**: remove unneeded reference, add eviction, implement unsubscribe, add `ThreadLocal.remove()`

---

**Q3: When would you use ZGC instead of G1GC?**

Use ZGC when:
- Pause time requirement is < 5ms (G1GC typically 10–50ms)
- Heap is very large (64GB+) — G1GC pauses scale with heap; ZGC doesn't
- Use case: HFT, real-time bidding, payments with strict SLA

Tradeoff: ZGC uses 10–15% more CPU for concurrent GC work. Worth it for high-SLA workloads; unnecessary for batch jobs.

---

**Q4: Explain what happens during a G1 Young GC.**

1. **Trigger**: Eden space fills up
2. **All threads stop** (stop-the-world begins)
3. **Roots scanned**: local variables and static fields pointing into Eden are found
4. **Live objects copied** from Eden + Survivor(from) → Survivor(to) or promoted to Old Gen (if old enough)
5. **Dead objects freed**: Eden and Survivor(from) are now empty — reusable
6. **Threads resume** (stop-the-world ends)

Duration depends on: number of live objects copied. G1 targets `MaxGCPauseMillis` by choosing an appropriate region set.

---

**Q5: What is the allocation rate and why does it matter?**

Allocation rate is megabytes allocated per second. It drives Young GC frequency — when Eden fills, a Young GC runs.

High allocation rate = more frequent Young GC. While each individual pause is short (20ms), if pauses happen every second under heavy load, the aggregate impact on p99 latency is significant.

After prolonged high allocation: old gen fills → Full GC → 500ms+ pause → user-visible latency spike.

Measure: `jstat` (watch Eden capacity usage growth rate) or JFR allocation profiling.

---

## Level 4: Staff / Principal (8+ years)

---

**Q1: Design a heap sizing strategy for a payment service with 20GB in-memory cache and a p99 SLA of 100ms on a 64GB RAM server.**

```
Heap allocation:
  Cache data:   20GB
  GC headroom:  +10GB (50% extra — young gen fills / promotion space)
  Young gen:    ~8GB (25% of 32GB heap)
  Old gen:      ~24GB (75%)
  Heap total:   32GB

Other JVM memory:
  Metaspace:    512MB
  Code cache:   256MB
  Thread stacks: 2GB (2000 threads × 1MB)
  OS overhead:   4GB

Total needed: ~39GB → fits in 64GB with 25GB margin

GC choice: G1GC with MaxGCPauseMillis=100
  → G1GC tracks pause target; with 32GB heap, achievable
  → ZGC if pauses exceeding 100ms in practice

Configuration:
  java -Xms32G -Xmx32G -XX:+UseG1GC -XX:MaxGCPauseMillis=100 \
       -Xlog:gc*:file=gc.log:time,uptime:filecount=10,filesize=100M myapp.jar
```

---

**Q2: How does GC behave differently under high allocation rate for ZGC vs G1GC?**

**G1GC under high allocation:**
- Eden fills fast → frequent Young GC (pauses stack up)
- Old gen fills → Full GC triggered → 500ms+ pause
- `MaxGCPauseMillis` helps but can't prevent Full GC if allocation outpaces collection

**ZGC under high allocation:**
- Concurrent collection keeps up as long as GC threads aren't overwhelmed
- If allocation rate exceeds concurrent collection rate: "allocation stall" — threads pause briefly waiting for GC to free memory
- ZGC auto-adjusts number of GC threads (`-XX:ConcGCThreads`)

Key difference: G1GC can fail catastrophically on allocation spikes (Full GC). ZGC degrades more gracefully.

---

**Q3: Your team wants to reduce cloud costs by shrinking the heap. What's your safe methodology?**

Never just reduce heap size in one step — you risk triggering constant Full GC.

Safe reduction process:
1. Measure current utilization: `jstat -gcutil <PID>` — what % of old gen is in use under peak load?
2. Find target: old gen should not exceed 70% under peak (leave 30% headroom for GC work)
3. Reduce in 10% increments, with 2-week monitoring per step
4. Monitors to check after each reduction:
   - Full GC frequency (should stay rare)
   - p99 latency (unchanged)
   - Old gen utilization under peak load (should stay <70%)
5. Stop reducing when any monitor shows degradation

---

**Q4: What is escape analysis and how does it affect GC?**

Escape analysis is a JIT optimization that determines whether an object "escapes" the creating method — i.e., becomes reachable from outside.

If an object doesn't escape:
- JIT may allocate it on the stack instead of the heap
- Stack allocation: freed when method returns — zero GC involvement
- Or: JIT eliminates the object entirely (scalar replacement)

```java
// JIT may allocate this Point on the stack — no GC involvement
public int distanceFrom(int x, int y) {
    Point p = new Point(x, y);      // doesn't escape this method
    return p.distanceTo(origin);
}
```

Practical impact: well-written, localized code creates objects that don't escape → lower allocation rate → less GC pressure. This is why "avoid unnecessary allocations" is real advice, not premature optimization.

---

**Q5: How would you architect a service to minimize GC impact under 100K RPS?**

1. **Object pooling for expensive objects**: reuse `ByteBuffer`, `StringBuilder`, request objects instead of allocating per-request
2. **Off-heap storage with `sun.misc.Unsafe` or mapped files**: cache large data outside GC's reach (Ehcache, Chronicle Map)
3. **Minimize object graph depth**: shallow, flat objects are faster to scan during GC
4. **Pre-size collections**: `new HashMap<>(expectedCapacity)` avoids rehashing allocations
5. **Use `Instant` and primitives**: avoid boxing/unboxing — Integer vs int creates allocation
6. **ZGC for the runtime**: removes pause impact entirely for the GC portion
7. **JFR continuous recording**: catch allocation regressions before they cause incidents

---

## Level 5: Distinguished Engineer

---

**Q1: How do concurrent GC algorithms like ZGC handle object moves without corrupting application threads reading those objects simultaneously?**

ZGC uses **load barriers** — tiny pieces of code inserted by the JIT into every object reference read.

When a thread reads a reference:
1. Load barrier checks a "remapped" bit in the reference — has this object been moved?
2. If yes: the barrier returns the forwarding pointer (new address), transparently
3. If no: return the reference directly

ZGC maintains a **color scheme** (1-2 bits in the pointer): "marked0", "marked1", "remapped" indicate where in the GC cycle the object is. When colors change, load barriers automatically remap stale pointers.

This is fundamentally different from G1GC which must stop-the-world to move objects (can't have live threads reading a half-moved address).

The cost: load barriers add ~5–10ns per reference read. This is the CPU tax for concurrent collection.

---

**Q2: When would off-heap memory management be preferable to on-heap, and what are the engineering tradeoffs?**

On-heap: GC manages memory automatically. Simple, safe, but subject to GC pauses and GC throughput limits.

Off-heap (`ByteBuffer.allocateDirect()`, `sun.misc.Unsafe`, mapped files, Chronicle Map):
- **When**: enormous datasets (>50GB) that would make GC pauses unacceptable; predictable latency requirement; data that doesn't need Java object semantics
- **Pros**: no GC pressure, predictable memory lifetimes, can share with native code
- **Cons**: manual lifecycle management (memory leaks are YOUR responsibility), no safety net, harder debugging, serialization overhead for Java object access

Real use: in-memory databases (like H2 with off-heap store), L2 caches (Ehcache, Chronicle Map), message queues (Aeron, Chronicle Queue). All of these use raw bytes off-heap, bypass GC entirely.

The engineering challenge: you're trading GC pauses for application-level memory bugs. Suitable for infrastructure libraries, not typical application code.

---

**Q3: How would you design a garbage collector from scratch for a system with 1TB of RAM and a 1ms pause SLA?**

Core insight: stop-the-world with 1TB heap is impossible — even at memory bandwidth of 100GB/sec, a full heap scan is 10 seconds.

Design requirements:
1. **No stop-the-world for heap scan**: must be fully concurrent — application threads and GC threads run simultaneously
2. **Tri-color marking**: objects are white (unvisited), gray (queued), black (done). Application threads must not expose white objects to GC as reachable (invariant: no black→white pointers)
3. **Write barriers**: on every reference store, check if we're creating a black→white edge; if so, re-shade gray
4. **Read barriers**: on every reference load, check color; ZGC-style load barriers for moved objects
5. **Concurrent compaction**: move objects to consolidate fragmentation; use forwarding pointers; prevent concurrent reads from seeing old address via load barriers
6. **Region-based**: never scan the whole heap; prioritize high-garbage regions (G1-style)
7. **Parallel GC threads**: scale with CPU count; concurrent phase uses all idle cores

Stop-the-world phases would be reduced to: (a) initial root scan (a few ms to scan thread stacks), (b) final re-marking (a few ms to catch writes that happened during concurrent marking). Everything else runs while application threads execute.

This is roughly the design of ZGC. The 1ms pause SLA is met because only root scanning and final re-marking require STW, and both are bounded by thread stack depth, not heap size.
