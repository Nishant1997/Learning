# Problems: Streams, Functional Patterns, and Performance

## Problem 1 (Medium): Stream Intermediate vs Terminal Operations

**Type:** Fundamentals + Performance

**Problem Statement:**
Explain what gets printed and why:

```java
List<Integer> numbers = List.of(1, 2, 3, 4, 5);

// Example 1: what's printed?
numbers.stream()
    .peek(n -> System.out.println("About to filter: " + n))
    .filter(n -> n > 2)
    .peek(n -> System.out.println("After filter: " + n))
    .collect(Collectors.toList());

// Example 2: why does nothing print?
numbers.stream()
    .filter(n -> n > 2)
    .peek(n -> System.out.println("Number: " + n));  // ← No output!
```

**Key Insight:**
Streams are lazy. Intermediate ops queue up. Terminal ops trigger execution.

---

## Problem 2 (Hard): Complex Stream Grouping

**Type:** Algorithm-like Problem

**Problem Statement:**
Given transaction data, compute multi-level grouping:

```java
record Transaction(String userId, String category, LocalDate date, BigDecimal amount) { }

List<Transaction> transactions = /* ... */;

// Find: by user, by category within user, by weekday within category
// aggregate: sum of amounts
// Result: User → Category → DayOfWeek → Sum
```

Questions:
1. Write using nested `groupingBy`
2. What's the time complexity?
3. How would you test this?

---

## Problem 3 (Medium): Optional Misuse

**Type:** Code Review

**Problem Statement:**
What's wrong with this code?

```java
public User getUser(String id) {
    return repository.findById(id)
        .map(user -> {
            System.out.println("Found user: " + user);
            return user;
        })
        .orElseThrow(() -> new UserNotFoundException(id));
}

// What about this?
public String getUserEmail(String id) {
    return repository.findById(id)
        .map(User::getEmail)
        .orElse(null);  // ← Bad?
}
```

**Better approach:**
- Use `ifPresentOrElse` for side effects
- Return empty Optional instead of null
- Avoid `get()` / `orElse(null)` anti-patterns

---

## Problem 4 (Hard): Parallel Stream Pitfalls

**Type:** Production Issue + Interview

**Problem Statement:**
This looks good but breaks under load:

```java
List<Order> orders = getOrders(1_000_000);

// Developer's code:
List<OrderReport> reports = orders.parallelStream()
    .map(this::buildReport)  // Uses 'this', shared state?
    .collect(Collectors.toList());
```

Questions:
1. When might this fail?
2. Is it actually faster?
3. When is parallel safe?

**Hint:** parallelStream is only faster if:
- Operations are CPU-intensive (not I/O)
- Cost of parallelization overhead is worth it
- No shared mutable state

---

## Problem 5 (Medium): Stream Reuse

**Type:** Catch-the-Bug

**Problem Statement:**
Why does this crash?

```java
Stream<Integer> stream = Stream.of(1, 2, 3)
    .filter(n -> n > 1);

List<Integer> result1 = stream.collect(Collectors.toList());  // ✓ Works
List<Integer> result2 = stream.collect(Collectors.toList());  // ✗ ERROR!
```

**Why:** Streams are consumed one-time use.

---

## Problem 6 (Hard): Custom Collector Design

**Type:** System Design

**Problem Statement:**
Collectors are complex. Implement a custom one:

```java
// Goal: collect elements into a custom container
public class FrequencyCollector implements Collector<String, ?, Map<String, Integer>> {
    @Override
    public Supplier<Map<String, Integer>> supplier() { /* */ }
    
    @Override
    public BiConsumer<Map<String,Integer>, String> accumulator() { /* */ }
    
    @Override
    public BinaryOperator<Map<String,Integer>> combiner() { /* */ }
    
    @Override
    public Function<Map<String,Integer>, Map<String,Integer>> finisher() { /* */ }
    
    @Override
    public Set<Characteristics> characteristics() { /* */ }
}
```

**Usage:**
```java
Map<String, Integer> freq = words.stream()
    .collect(new FrequencyCollector());
```

---

## Solutions Checklist

- [ ] Lazy evaluation understood
- [ ] Terminal operation always present
- [ ] No mutable shared state in parallel
- [ ] Optional used correctly (no null returns)
- [ ] Performance characteristics understood
