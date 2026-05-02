# Generics, Type System, and Immutability — Production Use Cases and Debugging

---

## Real Production Scenarios

### Scenario 1: Type-Safe Result Type Without Null / Exception Abuse

**Pain:** Services return `null` on failure, callers forget to check, `NullPointerException` in production.

**Solution:** Build a generic `Result<T>` type similar to Rust's `Result<T, E>`.

```java
public sealed interface Result<T> {
    record Success<T>(T value) implements Result<T> {}
    record Failure<T>(String error, Exception cause) implements Result<T> {}

    static <T> Result<T> of(T value) { return new Success<>(value); }
    static <T> Result<T> failure(String msg, Exception e) { return new Failure<>(msg, e); }

    default boolean isSuccess() { return this instanceof Success; }

    default T getOrThrow() {
        return switch (this) {
            case Success<T> s -> s.value();
            case Failure<T> f -> throw new RuntimeException(f.error(), f.cause());
        };
    }
}

// Usage:
public Result<User> findUser(Long id) {
    try {
        return Result.of(userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(id)));
    } catch (Exception e) {
        return Result.failure("User lookup failed for id=" + id, e);
    }
}

// Caller must handle both cases — no silent null
Result<User> result = findUser(123L);
if (result.isSuccess()) { ... }
else { log.warn(((Result.Failure<?>) result).error()); }
```

---

### Scenario 2: Immutable Domain Events for Audit Trail

**Requirement:** All state changes in an order management system must be recorded as immutable events. Events cannot be modified after creation.

```java
// Immutable event with all validation at construction time
public final class OrderConfirmedEvent {
    private final OrderId orderId;
    private final Instant confirmedAt;
    private final Money totalAmount;
    private final List<OrderItem> items;

    public OrderConfirmedEvent(OrderId orderId, Money totalAmount, List<OrderItem> items) {
        this.orderId     = Objects.requireNonNull(orderId, "orderId required");
        this.confirmedAt = Instant.now();
        this.totalAmount = Objects.requireNonNull(totalAmount, "amount required");
        this.items       = List.copyOf(items);  // immutable copy
    }

    // Only getters — no setters
    public OrderId getOrderId()     { return orderId; }
    public Instant getConfirmedAt() { return confirmedAt; }
    public Money getTotalAmount()   { return totalAmount; }
    public List<OrderItem> getItems() { return items; }  // already immutable
}
```

**Why immutability matters for events:**
- Concurrent readers need no synchronization — safe to share across threads
- Serialized to event store — any mutation would corrupt history
- Replay logic is predictable — events never change meaning

---

### Scenario 3: PECS in a Data Processing Pipeline

**Problem:** A pipeline utility needs to be able to copy items between collections of related types:

```java
// Breaks without wildcards — List<Integer> is not a List<Number>
public static <T> void pipe(List<T> source, List<T> sink) {
    sink.addAll(source);
}

List<Integer> ints = List.of(1, 2, 3);
List<Number> numbers = new ArrayList<>();
pipe(ints, numbers);  // COMPILE ERROR: List<Integer> != List<Number>

// Fixed with PECS:
public static <T> void pipe(List<? extends T> source, List<? super T> sink) {
    sink.addAll(source);
}

pipe(ints, numbers);  // works! Integer extends Number, Number supers Integer
```

**Where this pattern appears in the JDK:**
```java
// Collections.copy() uses exactly this
public static <T> void copy(List<? super T> dest, List<? extends T> src) { ... }
```

---

## Debugging Generics Issues

### Issue 1: Unchecked Cast Warning You Can't Ignore

```java
// From legacy serialization returning Object
Object deserialized = readFromFile();
Map<String, User> users = (Map<String, User>) deserialized;  // unchecked cast warning

// Happens silently at runtime when the map has a wrong type
users.get("alice").getEmail();  // ClassCastException — the map was Map<String, String>!
```

**Fix:** Defensive type check:
```java
@SuppressWarnings("unchecked")
private Map<String, User> safeDeserialize(Object o) {
    if (!(o instanceof Map<?,?> m)) throw new ClassCastException("Expected Map, got: " + o.getClass());
    // Spot-check the element types
    m.forEach((k, v) -> {
        if (!(k instanceof String) || !(v instanceof User)) {
            throw new ClassCastException("Wrong element types");
        }
    });
    return (Map<String, User>) m;
}
```

---

### Issue 2: Type Erasure Causing Runtime Confusion

```java
// This fails because generics are erased at runtime
public <T> T fromJson(String json, Class<T> type) {
    return mapper.readValue(json, type);  // works for simple types
}

// Fails for generic types: List<User>
List<User> users = fromJson(json, List.class);  // wrong! raw List
users.get(0).getEmail();  // ClassCastException — actually LinkedHashMap at runtime

// Fix: use TypeReference for generic types
List<User> users = mapper.readValue(json, new TypeReference<List<User>>() {});  // correct
```

---

### Issue 3: Mutating a "Defensively Copied" List

```java
// Subtle: the copy is shallow!
List<List<Integer>> outer = new ArrayList<>();
outer.add(new ArrayList<>(List.of(1, 2, 3)));

List<List<Integer>> copy = new ArrayList<>(outer);  // copies outer list, but inner lists are shared!
copy.get(0).add(999);   // modifies the inner list in outer too!
System.out.println(outer.get(0));  // [1, 2, 3, 999] — unexpected!

// For nested mutable structures, deep copy is required
List<List<Integer>> deepCopy = outer.stream()
    .map(ArrayList::new)  // copies each inner list
    .collect(Collectors.toList());
```

---

## Production Patterns for Immutability

### Thread-Safe Configuration Objects

```java
// Immutable config can be read by any thread without synchronization
public final class ServiceConfig {
    private final String endpoint;
    private final int timeoutMs;
    private final int maxRetries;
    private final Set<String> allowedOrigins;

    public ServiceConfig(String endpoint, int timeoutMs, int maxRetries, Set<String> origins) {
        this.endpoint       = Objects.requireNonNull(endpoint);
        this.timeoutMs      = validatePositive(timeoutMs, "timeoutMs");
        this.maxRetries     = validatePositive(maxRetries, "maxRetries");
        this.allowedOrigins = Set.copyOf(origins);  // immutable copy
    }

    // All getters, no setters
    // Hot reload: replace entire reference atomically
    // private volatile ServiceConfig currentConfig;  // atomic swap on updates
}
```

---

## Learn More
- [Generic Types and Type Erasure — Oracle Docs](https://docs.oracle.com/javase/tutorial/java/generics/erasure.html)
- [Java Wildcards — Baeldung](https://www.baeldung.com/java-generics-vs-extends-super)
- [Jackson TypeReference — Baeldung](https://www.baeldung.com/jackson-collection-array)
- [Defensive Copying — Effective Java Item 50](https://www.oreilly.com/library/view/effective-java-3rd/9780134686097/)
