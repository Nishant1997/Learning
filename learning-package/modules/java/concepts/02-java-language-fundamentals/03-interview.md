# Java Language Fundamentals — Interview Questions

---

## Level 1: Junior (0–2 years)

**Q1. What is the difference between `==` and `.equals()` in Java?**
> `==` checks if two references point to the same object in memory. `.equals()` checks logical content equality. For `String`, always use `.equals()` — `==` may return false even when the content is identical.

**Q2. Is Java pass-by-value or pass-by-reference?**
> Always pass-by-value. For objects, the value passed is a copy of the reference (memory address). You can mutate the object through that reference, but you cannot rebind the caller's variable to a new object.

**Q3. Why is `String` immutable in Java?**
> Immutability makes `String` safe to share without copying, allows the JVM to pool string literals, and ensures consistent `hashCode()` for use as map keys. Thread-safety comes for free.

**Q4. What's wrong with this code?**
```java
String result = "";
for (int i = 0; i < 10000; i++) {
    result += i;
}
```
> `String` concatenation in a loop creates a new `String` on every iteration — O(n²) allocations and copies. Use `StringBuilder` to achieve O(n).

**Q5. What is method overloading?**
> Multiple methods with the same name but different parameter signatures in the same class. The compiler selects which to call based on argument types at compile time.

---

## Level 2: Mid-Level (2–5 years)

**Q1. Explain why overriding `equals` without `hashCode` breaks `HashMap`.**
> HashMap places objects into buckets based on `hashCode`. Lookup computes `hashCode` to find the bucket, then uses `equals` to find the entry within that bucket. If `hashCode` isn't overridden, two "equal" objects hash to different buckets and `get()` returns null even though the key exists.

**Q2. What does "Java is always pass-by-value" mean for mutable objects?**
> The reference itself is passed by value (a copy of the address). You can mutate the object via that copy — caller sees those mutations. But if you reassign the parameter to a new object, the caller's reference is unaffected. A common bug: assuming that assigning `param = new ...` inside a method resets the caller's variable.

**Q3. What is the string pool, and when might `==` accidentally return true for Strings?**
> The JVM interns compile-time string literals, reusing one instance for equal values. So `"hello" == "hello"` returns true because both point to the interned constant. But a `String` from `new String()`, `ResultSet.getString()`, or `.toString()` is not interned → `==` returns false even with same content.

**Q4. What is the contract for `Object.hashCode()`?**
> 1. Deterministic within one JVM run. 2. Equal objects must have equal hashCodes. 3. Unequal objects may have equal hashCodes (collisions allowed but should be rare for performance).

**Q5. When should you use `var` (Java 10+), and what are the risks?**
> Use `var` when the type is obvious from the right-hand side (e.g., `var list = new ArrayList<String>()`). Avoid when type isn't clear from context — it harms readability. `var` is a local type inference feature, not dynamic typing — the type is still fixed at compile time.

---

## Level 3: Senior (5–8 years)

**Q1. A microservice serializes DTOs to JSON and sends them over the network. An engineer uses `==` on the received Strings. Reviews pass — it works in testing. Explain what will and won't be reliable in production.**
> Strings received from deserialization (Jackson, GSON) are heap-allocated, not interned. `==` will work by accident only when the JVM reuses the same constant (e.g., short, frequently repeated strings the JVM optimizes). In production, with many unique values or JVM versions that don't intern dynamically, `==` will return false. The fix is `.equals()`. Testing misses this because test frameworks often short-circuit with compile-time constants.

**Q2. How does `String.intern()` work and when is it dangerous?**
> `intern()` returns the canonical interned instance from the string pool. Useful to reduce memory when millions of strings share few unique values (e.g., city names from CSV). Dangerous when used blindly: the string pool lives in a fixed-size metaspace-adjacent area; interning millions of unique strings causes pool exhaustion and `OOM`.

**Q3. Walk through the memory lifecycle of this code:**
```java
void process(User user) {
    List<String> tags = user.getTags();
    tags.add("processed");
    log.info("Processed user {}", user.getId());
}
```
> `user` is a reference copy on the stack pointing to the `User` heap object. `user.getTags()` returns a reference to the `List` inside `User`. `tags.add("processed")` mutates that list — the `User` object's list is now modified. After `process()` returns, `user` and `tags` (stack references) are gone, but the modified `User` heap object remains alive until the caller releases it. This is a hidden mutation bug if the caller expects the user to be unchanged.

---

## Level 4: Staff / Principal (8+ years)

**Q1. You're reviewing a performance-critical service. An engineer proposes replacing all `String` keys in HashMaps with `long` primitive keys. Evaluate this.**
> Strong trade-off. `HashMap<Long, V>` boxes longs → 16 bytes overhead per `Long` object + GC pressure. `HashMap<String, V>` has varying hashCode cost per key length. A better approach: use a purpose-built long-keyed structure. In Java, `HashMap` with `long` keys can use a primitive map library (Eclipse Collections, Koloboke) — O(1) with no boxing, 3-5x memory reduction. At scale (100M entries), this can save gigabytes of heap and significantly reduce GC pause time.

**Q2. A junior engineer argues that immutability is always better. Where is immutability wrong?**
> In high-throughput systems with frequent updates to shared state, forced immutability causes allocations on every update. A `record` representing a frequently mutated counter is correct but inefficient. Use mutable value objects behind proper synchronization for hot paths. Immutability is a correctness default — mutability is a deliberate performance optimization where proven necessary.

---

## Level 5: Distinguished Engineer

**Q1. Java added value types (Project Valhalla) to address which fundamental limitation of the object model described in this section?**
> Every Java object carries a 16-byte header + indirection via reference. For small value types like `Pair<Int, Int>`, the overhead exceeds the data. Value types (primitive classes in Valhalla) allow objects to be stored inline in arrays and passed by value with no heap overhead — closing the gap between Java and C++/Rust. This changes the pass-by-value semantics meaningfully: small objects will behave like primitives, not references. The `equals`/`hashCode` contract remains, but identity semantics (`==` as reference check) are eliminated for value types by design.
