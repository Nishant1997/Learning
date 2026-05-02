# Streams, Functional Patterns, and Performance — Production Use Cases and Debugging

---

## Real-World Stream Use Cases

### Use Case 1: Aggregating Metrics From an Event Log

```java
// Given 1M+ events, compute: average response time per endpoint, grouped by hour
Map<String, Map<Integer, DoubleSummaryStatistics>> analysis = events.stream()
    .collect(Collectors.groupingBy(
        Event::getEndpoint,         // outer group: endpoint
        Collectors.groupingBy(
            e -> e.getTimestamp().getHour(),   // inner group: hour
            Collectors.summarizingDouble(Event::getResponseTimeMs)  // stats
        )
    ));

// Access:
DoubleSummaryStatistics stats = analysis.get("/api/orders").get(14);  // 2 PM
System.out.printf("Avg: %.2f ms, Max: %.2f ms, Count: %d%n",
    stats.getAverage(), stats.getMax(), stats.getCount());
```

This replaces ~50 lines of nested loop code with a readable, composable pipeline.

---

### Use Case 2: Transforming Paginated API Responses

```java
// Collect all pages from a paginated API into a flat stream
Stream<Order> allOrders = Stream.iterate(
    orderService.getPage(0, 100),   // first page
    page -> !page.isLast(),         // continue while not last
    page -> orderService.getPage(page.getNumber() + 1, 100)  // next page
).flatMap(page -> page.getContent().stream());

// Process all orders without materializing every page in memory simultaneously
Map<String, Long> ordersByStatus = allOrders
    .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
```

---

### Use Case 3: Parallel Processing With Bounded Concurrency

```java
// Process 10K items concurrently with up to 8 threads (don't use parallelStream for I/O!)
ExecutorService pool = Executors.newFixedThreadPool(8);

List<CompletableFuture<ProcessResult>> futures = items.stream()
    .map(item -> CompletableFuture.supplyAsync(() -> processItem(item), pool))
    .collect(Collectors.toList());

// Wait for all and collect results
List<ProcessResult> results = futures.stream()
    .map(CompletableFuture::join)
    .collect(Collectors.toList());

pool.shutdown();
```

**Why not `parallelStream`?** `parallelStream` uses the common ForkJoinPool (shared with all parallel streams in the JVM). If your operations block on I/O, you starve that pool. Use a dedicated executor for I/O-bound parallelism.

---

## Performance Bugs With Streams

### Bug 1: Collecting a Stream Twice

```java
Stream<Order> orders = fetchOrders().stream();

long count = orders.count();          // terminal — stream is consumed!
List<Order> list = orders.collect(Collectors.toList());  // IllegalStateException!
// "stream has already been operated upon or closed"
```

**Fix:** Don't try to reuse streams. Create a new stream from the source, or collect to a `List` first.

---

### Bug 2: Sorted/Distinct on Huge Streams

```java
// This looks innocent but holds ALL elements in memory before emitting any
orders.stream()
    .sorted(Comparator.comparing(Order::getTotal).reversed())   // buffers all!
    .limit(100)
    .collect(Collectors.toList());
```

For 1M orders: all 1M are sorted, then 100 are kept. Fix: use a database `ORDER BY LIMIT` query instead.

**When `sorted()` is dangerous:**
- Large streams not bounded before sort
- `distinct()` on unbounded streams (also buffers all unique values seen)

---

### Bug 3: Side Effects in Stream Pipelines

```java
// BUG: the counter is modified from within a stream — works in sequential but breaks in parallel
AtomicInteger processed = new AtomicInteger();
List<String> results = items.stream()
    .filter(item -> {
        processed.incrementAndGet();   // side effect!
        return isValid(item);
    })
    .map(this::transform)
    .collect(Collectors.toList());

// In parallel: filter may run in unpredictable order; processed.get() is correct due to
// AtomicInteger, but the side effect inside filter is still a design smell.
// Better: just count the result list
int processedCount = results.size();
```

---

### Bug 4: Optional.get() Without Checking

```java
// This will throw NoSuchElementException if stream is empty
Order largest = orders.stream()
    .max(Comparator.comparing(Order::getTotal))
    .get();   // BUG if orders is empty!

// Fix: always use orElseThrow with meaningful message, or orElse
Order largest = orders.stream()
    .max(Comparator.comparing(Order::getTotal))
    .orElseThrow(() -> new OrderNotFoundException("No orders found"));
```

---

## Debugging Stream Issues in Production

### How to Profile Stream Performance

```bash
# Enable JFR with allocation profiling
jcmd <PID> JFR.start duration=60s settings=profile filename=/tmp/stream-profile.jfr

# In JDK Mission Control: Memory > Allocation > Top Allocating Methods
# Look for: Streams, Collectors, Lambda$xxx — any of these dominating = stream overhead
```

### Adding Debugging peek()

```java
// Insert peek() between operations to observe what's flowing through
orders.stream()
    .filter(o -> o.getStatus() == OrderStatus.PENDING)
    .peek(o -> log.debug("After filter: orderId={}", o.getId()))
    .map(this::enrich)
    .peek(o -> log.debug("After enrich: orderId={}", o.getId()))
    .collect(Collectors.toList());

// Remove peek() in production — it adds overhead and log volume
```

---

## Practical Collectors Reference

```java
// Count
.collect(Collectors.counting())

// Sum, average, stats
.collect(Collectors.summingLong(Order::getQuantity))
.collect(Collectors.averagingDouble(Order::getTotal))
.collect(Collectors.summarizingDouble(Order::getTotal))

// Partition into true/false
Map<Boolean, List<Order>> partitioned = orders.stream()
    .collect(Collectors.partitioningBy(o -> o.getTotal() > 1000));

// Join strings
.collect(Collectors.joining(", ", "[", "]"))

// To specific collection type
.collect(Collectors.toCollection(TreeSet::new))

// Unmodifiable
.collect(Collectors.toUnmodifiableList())
```

---

## Learn More
- [Stream.iterate() — Oracle Docs](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/stream/Stream.html#iterate(T,java.util.function.Predicate,java.util.function.UnaryOperator))
- [CompletableFuture Guide — Baeldung](https://www.baeldung.com/java-completablefuture)
- [Java Stream Performance — Baeldung](https://www.baeldung.com/java-stream-vs-loop)
- [Custom Collectors — Baeldung](https://www.baeldung.com/java-8-collectors)
