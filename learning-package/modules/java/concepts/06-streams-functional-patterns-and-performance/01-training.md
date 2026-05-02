# Streams, Functional Patterns, and Performance — Training

## Why This Matters

Streams can make data transformation code dramatically clearer — or dramatically slower. Understanding when streams help and when they hurt is what separates engineers who reach for them by default from engineers who choose deliberately.

---

## The Stream Model

Every stream pipeline has three parts:

1. **Source** — where data comes from
2. **Intermediate operations** — lazily evaluated transformations
3. **Terminal operation** — triggers evaluation, produces a result

```java
List<Integer> numbers = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

int result = numbers.stream()           // source
    .filter(n -> n % 2 == 0)           // intermediate — lazy
    .map(n -> n * n)                    // intermediate — lazy
    .reduce(0, Integer::sum);           // terminal — triggers evaluation

// Short-circuit example: stops at first match
Optional<Integer> first = numbers.stream()
    .filter(n -> n > 5)
    .findFirst();   // only processes until first match found
```

**Key property — laziness:** Nothing happens until the terminal operation. `filter` and `map` are just descriptions. This allows the JVM to optimize and short-circuit.

---

## Essential Intermediate Operations

```java
List<Employee> employees = ...;

// filter: keep elements matching predicate
employees.stream()
    .filter(e -> e.getSalary() > 100_000)

// map: transform each element
employees.stream()
    .map(Employee::getName)   // Stream<String>

// flatMap: transform each element into a stream, then flatten
employees.stream()
    .flatMap(e -> e.getProjects().stream())   // Stream<Project>

// sorted: sort (consumes entire stream before emitting)
employees.stream()
    .sorted(Comparator.comparing(Employee::getSalary).reversed())

// distinct: remove duplicates (also eager, uses equals/hashCode)
employees.stream()
    .map(Employee::getDepartment)
    .distinct()

// limit / skip: pagination-style
employees.stream()
    .skip(10)
    .limit(5)   // elements 11-15
```

---

## Essential Terminal Operations

```java
// collect: accumulate into collection or map
List<String> names = employees.stream()
    .map(Employee::getName)
    .collect(Collectors.toList());   // or Collectors.toUnmodifiableList()

// groupingBy: group into map
Map<String, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));

// counting
Map<String, Long> countByDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));

// joining
String allNames = employees.stream()
    .map(Employee::getName)
    .collect(Collectors.joining(", "));

// reduce: fold into single value
Optional<BigDecimal> totalSalary = employees.stream()
    .map(Employee::getSalary)
    .reduce(BigDecimal::add);

// forEach: side-effect (use sparingly)
employees.stream()
    .filter(Employee::isActive)
    .forEach(emailService::notify);

// anyMatch / allMatch / noneMatch: short-circuit predicates
boolean anyHighEarner = employees.stream()
    .anyMatch(e -> e.getSalary().compareTo(BigDecimal.valueOf(500_000)) > 0);
```

---

## Optional — Modeling Absence Safely

`Optional<T>` explicitly represents a value that may or may not be present. It forces callers to acknowledge the absence case.

```java
// Without Optional: NPE risk if caller forgets null check
public User findByEmail(String email) {
    return users.get(email);   // returns null if not found
}

// With Optional: absence is explicit in the type
public Optional<User> findByEmail(String email) {
    return Optional.ofNullable(users.get(email));
}

// Caller must handle absence
Optional<User> user = findByEmail("alice@example.com");

// Approach 1: check and get
if (user.isPresent()) {
    processUser(user.get());
}

// Approach 2: map chain — only executes if present
user.map(User::getProfile)
    .map(Profile::getBio)
    .ifPresent(bio -> log.info("Bio: {}", bio));

// Approach 3: default value
String email = user.map(User::getEmail).orElse("unknown");

// Approach 4: throw if absent
User u = user.orElseThrow(() -> new UserNotFoundException("alice@example.com"));
```

---

## Performance Considerations

### Streams Add Overhead in Tight Loops

```java
// For 10 elements: stream overhead > work done
IntStream.range(0, 10).reduce(0, Integer::sum);  // overkill

// For 10 elements: direct loop is cleaner and faster
int sum = 0;
for (int i = 0; i < 10; i++) sum += i;
```

### Use Primitive Streams to Avoid Boxing

```java
// Bad: autoboxes each int to Integer — allocations!
List<Integer> list = ...;
int sum = list.stream()
    .mapToInt(Integer::intValue)    // unbox
    .sum();

// Better: use IntStream from the start
int[] arr = {1, 2, 3, 4, 5};
int sum = IntStream.of(arr).sum();  // no boxing

// Primitive stream helpers:
IntStream.range(0, 100)             // 0..99
IntStream.rangeClosed(0, 100)       // 0..100
DoubleStream.of(1.0, 2.0, 3.0)
LongStream.of(1L, 2L, 3L)
```

### Parallel Streams — Use With Caution

```java
// Good: CPU-bound, no shared state, large enough to justify overhead
long count = list.parallelStream()
    .filter(this::expensivePredicate)   // CPU-bound check
    .count();

// Bad: shared mutable state — data corruption!
List<String> results = new ArrayList<>();
list.parallelStream()
    .forEach(s -> results.add(process(s)));  // ArrayList is NOT thread-safe!

// Fix: use thread-safe collector
List<String> results = list.parallelStream()
    .map(this::process)
    .collect(Collectors.toList());   // Collectors.toList() is thread-safe

// Bad: blocking I/O in parallel stream — wastes ForkJoinPool threads
list.parallelStream()
    .forEach(item -> httpClient.post(...));  // blocks threads!
// Use CompletableFuture with a dedicated executor for I/O parallelism
```

---

## When to Use Loops vs Streams

| Situation | Prefer |
|-----------|--------|
| Data transformation pipeline | Streams |
| Readability for grouping, joining, counting | Streams |
| Tight inner loop, performance-critical | Loop |
| Mutation of external state | Loop (streams discourage this for good reason) |
| Early exit patterns (break/continue) | Loop |
| Primitive arrays at scale | Loop or IntStream |

---

## Learn More
- [Java 8 Stream API — Baeldung](https://www.baeldung.com/java-8-streams)
- [Collectors Guide — Baeldung](https://www.baeldung.com/java-8-collectors)
- [Optional — Baeldung](https://www.baeldung.com/java-optional)
- [Parallel Streams — Baeldung](https://www.baeldung.com/java-when-to-use-parallel-stream)
- [Stream Performance Testing — JMH Benchmarks](https://openjdk.org/projects/code-tools/jmh/)
