# Streams, Functional Patterns, and Performance — Interview Questions

---

## Level 1: Junior (0–2 years)

**Q1. What is the difference between an intermediate and a terminal stream operation?**
> Intermediate operations (filter, map, sorted) are lazy — they do nothing until a terminal operation is called. Terminal operations (collect, reduce, forEach) trigger evaluation and produce a result or side effect.

**Q2. What is `map()` vs `flatMap()`?**
> `map()` transforms each element into one other element (1-to-1). `flatMap()` transforms each element into a stream, then flattens all those streams into one (1-to-many).

**Q3. How do you get the first element from a stream that matches a condition?**
> `stream.filter(predicate).findFirst()` — returns an `Optional<T>`.

**Q4. What is `Optional` and why is it better than returning `null`?**
> `Optional<T>` is a container that explicitly represents "might not have a value." Unlike `null`, the type forces callers to handle the absent case — `orElse()`, `orElseThrow()`, `ifPresent()`. Reduces NPE bugs.

**Q5. Can you reuse a stream?**
> No. A stream can only be consumed once. Calling a terminal operation on an already-consumed stream throws `IllegalStateException`.

---

## Level 2: Mid-Level (2–5 years)

**Q1. Why can parallel streams degrade performance instead of improving it?**
> Thread coordination overhead. For small collections, the ForkJoinPool overhead exceeds the gain. For blocking I/O operations, parallel streams block common pool threads. For non-associative operations, results may be incorrect. Parallel streams improve performance only for CPU-bound work on large datasets with no shared state.

**Q2. Write a stream expression to group employees by department and count them.**
```java
Map<String, Long> countByDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));
```

**Q3. When would you prefer a traditional for-loop over streams?**
> When: performance is critical in a tight inner loop, you need early exit (break/continue equivalent is awkward in streams), you're mutating local state, the logic is complex enough that the stream chain becomes unreadable, or you're working with primitives where boxing overhead matters.

**Q4. What is `Collectors.partitioningBy()` and when is it useful?**
> Splits a stream into two groups based on a predicate: `{true: [...], false: [...]}`. Useful to separate valid/invalid, active/inactive, etc. in one pass instead of two filters.

**Q5. What is the purpose of `Optional.orElseThrow()`?**
> Express that the absence of a value represents an error condition. `orElseThrow(() -> new NotFoundException(...))` throws a specific exception if empty — cleaner than `if (opt.isEmpty()) throw ...`.

---

## Level 3: Senior (5–8 years)

**Q1. You have a stream of 5 million records to process. Using `parallelStream()` made it slower. Explain the possible causes.**
> (1) Task granularity too small — each element's work is less than thread coordination overhead. (2) Operations are I/O-bound — parallel threads block, consuming ForkJoinPool threads and causing thread starvation. (3) Collectors used are synchronized internally — `groupingBy` with an `ArrayList` merger serializes updates. (4) Machine has limited CPU cores — parallelism helps only up to core count. Diagnosis: profile with JFR, check thread wait times.

**Q2. How would you process a stream of 10M items where each item requires an HTTP call, with a concurrency limit of 20?**
> Use `CompletableFuture` with a custom executor sized to 20 threads, not `parallelStream`. Create a `List<CompletableFuture<T>>` from the source list, submit to the executor, then `CompletableFuture.allOf(...)` to join all. `parallelStream` uses the shared ForkJoinPool with a size equal to CPU count (typically 8-16), wrong for I/O-bound work.

**Q3. Explain how sorting inside a stream pipeline differs from database-level sorting, and when each is appropriate.**
> Stream `sorted()` loads all elements into memory on the processing node, sorts, then emits. For 1M rows: that's ~100MB in memory, O(n log n) CPU. Database `ORDER BY` uses an index (O(log n) for indexed column) or server-side sort with disk spill. For pagination (`ORDER BY LIMIT 100 OFFSET 0`), database is 100x faster. Stream sorting is appropriate only when working with in-memory data that's already loaded.

---

## Level 4: Staff / Principal (8+ years)

**Q1. A team is using streams for everything including tight inner loops that run 50K times/second. Your profiler shows `Lambda$xxx.apply()` in the hot path. What is happening and how do you fix it?**
> Lambda instances are created per invocation in some JVM configurations (depends on JIT behavior and capture context). Repeated boxing in `Stream<Integer>` vs `IntStream` adds GC allocation pressure. For 50K/sec hot paths: measure first with JFR allocation profiling. If streams dominate, rewrite hot paths to loops, use primitive arrays and `IntStream`, or extract lambdas to static method references (reduces allocation). Never assume streams are free — benchmark with JMH.

**Q2. Compare `Optional` chaining to Railway-Oriented Programming. When is one better than the other?**
> `Optional` map chains work for single-valued absent checks (find user, find profile, find bio). For multi-step operations where each step can fail with a *different meaningful error*, `Optional` loses the error reason (collapse to empty). Railway-oriented programming (a la `Result<T,E>` or `Either<L,R>`) preserves the error at each step. In Java: use `Optional` for "not found" patterns; use custom `Result<T>` type for multi-step processes where failure reason must be propagated.

---

## Level 5: Distinguished Engineer

**Q1. Functional programming in Java via streams added immutability and transformation pipelines. What limitations remain vs a genuine functional language, and when does this matter in practice?**
> Java's FP is superficial: lambdas capture mutable variables by reference (must be effectively final is a weak constraint), exceptions break referential transparency (a pure function must not throw), the JVM doesn't support tail call optimization (deep recursion stacks overflow), and streams don't compose laziness across module boundaries like Haskell's lazy evaluation does. In practice this matters when: designing a complex pipeline where intermediate errors must be modeled (use Result types), building recursive algorithms on large inputs (must use iterative approach), or expecting performance from stream fusion (Java stream fusion is limited compared to Haskell's deforestation). For most Java production code, streams provide a good practical subset of FP benefits without requiring paradigm shift.
