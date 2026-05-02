# Collections and Complexity — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: basic definitions, Big-O awareness, knowing what each collection does.*

**Q1. What is the time complexity of `ArrayList.get(i)`, `LinkedList.get(i)`, and `HashMap.get(key)`?**
> ArrayList is O(1) — direct array indexing. LinkedList is O(n) — must traverse from head. HashMap is O(1) average — hash lookup, but O(n) worst case with collisions.

**Q2. When would you use a `HashSet` instead of a `List`?**
> When you need fast membership tests (O(1) contains) and don't care about duplicates or order.

**Q3. What's wrong with using `==` to compare keys in a `HashMap`?**
> `HashMap` uses `.equals()` for key comparison, not `==`. If your custom class doesn't override `equals`, two objects with same content are treated as different keys.

**Q4. What does it mean that `String` is a good map key?**
> `String` is immutable and has a properly implemented `hashCode()` and `equals()`. Immutability ensures the hash won't change after insertion.

**Q5. What happens if you sort a `HashSet`?**
> `HashSet` doesn't maintain order. To iterate in sorted order, convert to a `List` and sort, or use a `TreeSet`.

---

## Level 2: Mid-Level (2–5 years)
*Tests: tradeoffs, practical selection, custom key correctness.*

**Q1. Your API returns a list of users. The caller will frequently call `contains()`. Should you return `List` or `Set`?**
> Return a `Set` (or document that contains is O(1)). `List.contains()` is O(n). If callers need both ordered iteration and fast lookup, consider returning a `LinkedHashSet`.

**Q2. Explain the `equals`/`hashCode` contract and what breaks when it's violated.**
> Objects that are `equals` must have the same `hashCode`. If you override `equals` without `hashCode`, two equal objects end up in different buckets → `HashMap.get()` finds nothing. If `hashCode` changes after insertion (mutable key), the entry becomes unreachable.

**Q3. What's the difference between `HashMap` and `LinkedHashMap`? When do you use `LinkedHashMap`?**
> `HashMap` has no iteration order guarantee. `LinkedHashMap` maintains insertion order (or access order with constructor flag). Use `LinkedHashMap` for LRU caches, or when you need to preserve the order items were added.

**Q4. You have a collection of 10M integer IDs. Which data structure gives you the best memory and lookup speed?**
> A `HashSet<Integer>` uses ~320MB (overhead per object). A sorted `int[]` + binary search uses ~40MB and O(log n). If you can sort upfront and don't mutate, use a sorted `int[]`. Otherwise `HashSet<Integer>` is fine.

**Q5. What's the difference between `PriorityQueue.peek()` and `PriorityQueue.poll()`?**
> `peek()` returns the minimum element without removing it — O(1). `poll()` removes and returns the minimum — O(log n). Use `peek()` when you only need to inspect the min.

---

## Level 3: Senior (5–8 years)
*Tests: system-level reasoning, performance diagnosis, architectural fit.*

**Q1. Your service is receiving HTTP requests that take 500ms to process. You added an in-memory cache (HashMap) and latency is now 50ms but you're seeing OOM after 8 hours. What happened and how would you fix it?**
> The cache is growing unboundedly — typical HashMaps have no eviction. After 8 hours, it holds millions of entries. Fix: use a bounded LRU cache (`LinkedHashMap` with `removeEldestEntry`), or Caffeine/Guava with size and TTL limits. Also monitor cache size periodically in production.

**Q2. You're designing a leaderboard service showing Top 100 players by score in real-time. Score updates arrive at 10K/sec. What data structure would you use?**
> A `TreeMap<Integer, Set<PlayerId>>` (score → players with that score). `floorEntry` and `subMap` give efficient range access. Alternatively a sorted set or skip list. For 100K players and 10K updates/sec, log-time updates are acceptable.

**Q3. Explain how Java 8 improved HashMap worst-case performance.**
> Before Java 8: hash collision causes O(n) bucket scan (linked-list chain). From Java 8: when a bucket's chain exceeds 8 entries, it's converted to a red-black tree — O(log n) worst case instead of O(n). This protects against hash flooding attacks.

**Q4. Walk me through what happens when you insert 1 million entries into a `HashMap` initialized with default capacity.**
> Initial capacity: 16. Load factor: 0.75 → rehash at 12 entries, then 24, 48, ... ~20 rehashes total to reach 1M. Each rehash doubles array and rehashes all existing entries — O(n) per rehash. Total extra work: O(n log n) vs O(n) if sized upfront. Fix: `new HashMap<>(1 << 21)` — size to nearest power of 2 above 1M/0.75.

**Q5. In a multi-threaded service, you shared a `HashMap` with synchronized access. Latency is 3x worse than expected. Diagnose and fix.**
> `Collections.synchronizedMap` wraps every operation in a coarse `synchronized(mutex)` — all threads serialize. Switch to `ConcurrentHashMap` which uses segment-level locking (Java 7) or CAS operations (Java 8+) allowing concurrent reads and writes without serializing all threads.

---

## Level 4: Staff / Principal (8+ years)
*Tests: design decisions, architectural correctness, team-level impact.*

**Q1. Your team is building a high-throughput event processing system. An engineer suggests all deduplication should use `ConcurrentHashMap`. Review this decision.**
> Valid for short windows, but `ConcurrentHashMap` has no TTL — it grows unboundedly for infinite dedup. You need: (1) a bounded structure with TTL eviction (e.g. Caffeine), (2) explicit eviction logic, or (3) an append-only log with time-windowed compaction. The right answer depends on: how long the dedup window is, read/write ratio, memory constraints, and whether false positives are acceptable (if so, Bloom filter uses 1/100th the memory).

**Q2. A developer on your team wrote `List<Map<String, Object>>` as the return type for an API. What's wrong and how would you improve it?**
> It's untyped, opaque, and an evolving contract nightmare. Any caller must read implementation to know what keys exist. Replace with a typed domain object. `List<Map<String, Object>>` is fine for dynamic/schema-less data, but for a stable API it signals missing domain modeling. Define a class, use records, add javadoc to the contract.

**Q3. You're designing a read-heavy lookup system (100M reads/day, 10K writes/day). The data fits in memory. What collection strategy would you choose?**
> Immutable snapshot served from `HashMap` (or `ImmutableMap`), rebuilt on each write. Reads take no locks at all — no contention. Writers atomically swap the reference. This is the copy-on-write pattern. For very large datasets, use sharded HashMaps or consider off-heap storage to reduce GC pressure.

---

## Level 5: Distinguished Engineer
*Tests: first-principles reasoning, cross-system thinking, challenging the premise.*

**Q1. Why do general-purpose hash maps remain dominant after 60 years of data structure research? What's the fundamental reason O(1) average hash beats O(log n) tree in practice?**
> Cache hierarchy. O(log n) trees have O(log n) random memory accesses. Each access is a potential cache miss. On modern hardware, a cache miss costs 200+ cycles. For n=1M, that's ~20 pointer chases × 200 cycles = 4000 cycles. A hash map resolves in 1–2 memory accesses = 400–800 cycles. The theoretical complexity gap is smaller than hardware realities. Research in trees (B-trees, ART, tries) optimizes specifically for cache locality — the real battle is cache misses per operation, not asymptotic complexity.

**Q2. At what scale does the JVM collection framework become insufficient for production systems? What do engineers do instead?**
> JVM collections have per-object overhead (16-byte header + reference boxing). A `HashMap<Integer, Integer>` for 100M entries takes ~5GB. Off-heap solutions (Chronicle Map, RoaringBitmap, Arrow) eliminate GC pressure entirely and reduce memory 10-50x. At Facebook-scale, systems use custom hash tables in native code (via JNI or Panama), or move entirely to columnar formats (Parquet/Arrow). The threshold is roughly: when collection dominates GC pause time or when memory cost exceeds 10x columnar storage.
