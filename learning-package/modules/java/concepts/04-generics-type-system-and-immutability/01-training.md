# Generics, Type System, and Immutability — Training

## Why This Matters

Generics give you type safety at compile time, eliminating a whole class of `ClassCastException` bugs. Immutability eliminates another class of bugs — shared state mutation. Together, they make code that's correct by construction rather than by convention.

---

## Generics Essentials

### What Generics Solve

```java
// Without generics (pre-Java 5): type-unsafe, requires cast everywhere
List list = new ArrayList();
list.add("hello");
list.add(42);           // no error — but wrong!
String s = (String) list.get(1);  // ClassCastException at runtime!

// With generics: error caught at compile time
List<String> list = new ArrayList<>();
list.add("hello");
list.add(42);  // COMPILE ERROR — caught before deployment
```

### Type Erasure

Generics exist only at compile time. At runtime, `List<String>` and `List<Integer>` are both just `List`. The JVM doesn't know about `<String>`.

```java
List<String> strings = new ArrayList<>();
List<Integer> ints = new ArrayList<>();
System.out.println(strings.getClass() == ints.getClass());  // true! both are ArrayList.class
```

**Implication:** You cannot use `instanceof` with generics at runtime:
```java
if (obj instanceof List<String>) { }  // COMPILE ERROR
if (obj instanceof List<?>) { }       // ok — unbounded wildcard is ok
```

---

## Wildcards and PECS

The rules for wildcards derive from one principle: **what can you safely read vs write?**

### `? extends T` — Producer (Read)

You can **read** items as `T`, but **cannot write** (you don't know the exact subtype).

```java
// Accepts: List<Integer>, List<Double>, List<Number>
void printNumbers(List<? extends Number> numbers) {
    for (Number n : numbers) {   // safe: every element IS-A Number
        System.out.println(n.doubleValue());
    }
    // numbers.add(5);   // COMPILE ERROR — can't add: is it List<Integer>? List<Double>?
}
```

### `? super T` — Consumer (Write)

You can **write** `T` items in, but **reading** gives you `Object` (safe but imprecise).

```java
// Accepts: List<Integer>, List<Number>, List<Object>
void copyInts(List<Integer> source, List<? super Integer> dest) {
    for (Integer i : source) {
        dest.add(i);   // safe: Integer fits into any List<Integer/Number/Object>
    }
    // Integer x = dest.get(0);   // COMPILE ERROR — can't assume type
    Object x = dest.get(0);       // ok as Object
}
```

### PECS — Producer Extends, Consumer Super

**Memory trick:** PECS — when the collection **produces** values for you (you read from it), use `extends`. When it **consumes** values from you (you write into it), use `super`.

```java
// Full copy utility demonstrating both
public static <T> void copy(List<? extends T> source, List<? super T> dest) {
    for (T item : source) {  // extends — reading from source
        dest.add(item);      // super — writing to dest
    }
}
```

---

## Generic Type Bounds

### Upper Bound `<T extends X>` — Restrict What Types Are Accepted

```java
// T must be Comparable to itself (needed to find the maximum)
public <T extends Comparable<T>> T max(List<T> list) {
    return list.stream().max(Comparator.naturalOrder()).orElseThrow();
}

// Multiple bounds: T must extend Animal AND implement Serializable
public <T extends Animal & Serializable> void save(T animal) { ... }
```

### Unbounded Wildcard `<?>` — Unknown Type

```java
// Valid for operations that don't care about element type
void printList(List<?> list) {
    for (Object o : list) System.out.println(o);  // Object operations only
}
```

---

## Immutability as Engineering Leverage

Immutable objects can be safely shared across threads, freely aliased, and reasoned about locally without tracking mutations.

### How to Build an Immutable Class

1. Declare class `final` (prevents subclass from making it mutable)
2. All fields `private final`
3. No setters
4. Defensive copy mutable inputs
5. Return unmodifiable views or copies for mutable fields

```java
public final class Address {
    private final String street;
    private final String city;
    private final List<String> tags;  // mutable type — needs defensive handling

    public Address(String street, String city, List<String> tags) {
        this.street = Objects.requireNonNull(street);
        this.city   = Objects.requireNonNull(city);
        this.tags   = List.copyOf(tags);   // defensive copy, immutable list
    }

    public String getStreet() { return street; }
    public String getCity()   { return city;   }
    public List<String> getTags() { return tags; }  // List.copyOf is already immutable
}
```

### Wither Pattern — Immutable Updates

```java
public final class Config {
    private final int timeout;
    private final String host;

    public Config(int timeout, String host) {
        this.timeout = timeout;
        this.host = host;
    }

    // "wither" methods return a new instance with one field changed
    public Config withTimeout(int newTimeout) {
        return new Config(newTimeout, this.host);
    }

    public Config withHost(String newHost) {
        return new Config(this.timeout, newHost);
    }
}

// Usage: readable, chainable, non-destructive
Config prod = new Config(30, "api.example.com")
    .withTimeout(60);  // new instance — original unchanged
```

### Java Records (Java 16+) — Best for Value Objects

```java
// Compiler generates constructor, equals, hashCode, toString
public record Point(int x, int y) {}
public record Money(BigDecimal amount, Currency currency) {
    // Compact constructor for validation
    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        if (amount.signum() < 0) throw new IllegalArgumentException("amount must be non-negative");
    }
}
```

---

## Type Safety Practices

### Avoid Raw Types
```java
List list = new ArrayList();  // raw — no type checking
List<String> list = new ArrayList<>();  // parameterized — compile-time safety
```

### Minimize Unchecked Casts — Isolate Them
```java
// If you must cast (e.g., reading from legacy API), isolate it
@SuppressWarnings("unchecked")
private static <T> T uncheckedCast(Object o) {
    return (T) o;   // isolated: one place, documented, suppressable
}
```

---

## Learn More
- [Generics in Java — Baeldung](https://www.baeldung.com/java-generics)
- [PECS (Producer Extends Consumer Super) — Stack Overflow canonical](https://stackoverflow.com/questions/2723397/what-is-pecs-producer-extends-consumer-super)
- [Immutable Objects in Java — Baeldung](https://www.baeldung.com/java-immutable-object)
- [Java Records — Baeldung](https://www.baeldung.com/java-record-keyword)
- [Effective Java Item 26–32: Generics](https://www.oreilly.com/library/view/effective-java-3rd/9780134686097/)
