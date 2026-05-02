# Generics, Type System, and Immutability — Interview Questions

---

## Level 1: Junior (0–2 years)

**Q1. What is the main benefit of using generics?**
> Type safety at compile time. Without generics, you'd use raw `Object` and cast everywhere — bugs only surface at runtime. With generics, incorrect types are caught at compile time before deployment.

**Q2. What does `<T>` mean in a method signature?**
> `T` is a type parameter — a placeholder that the caller fills in with a real type. `<T>` declares that the method is generic. For example, `<T> T max(List<T> list)` works for any type T.

**Q3. What is an immutable object? Give an example from the JDK.**
> An object whose state can never change after creation. `String`, `Integer`, `LocalDate` are immutable. Immutability makes them safe to share between threads and use as map keys.

**Q4. Why is `String` safe to use as a `HashMap` key but a mutable object is not?**
> HashMap relies on `hashCode()` staying the same after insertion. `String` is immutable — its `hashCode` never changes. A mutable object can have its fields changed after insertion, changing its `hashCode`, making the entry permanently lost in the map.

**Q5. What is the difference between `List<?>` and `List<Object>`?**
> `List<?>` can reference a `List<String>`, `List<Integer>`, etc. — any typed list. `List<Object>` specifically holds `Object` references and cannot be assigned a `List<String>`.

---

## Level 2: Mid-Level (2–5 years)

**Q1. Explain PECS. When do you use `? extends` vs `? super`?**
> PECS: Producer Extends, Consumer Super. Use `? extends T` when the list gives you values (you read from it). Use `? super T` when you put values into it. You cannot write to `? extends` (unknown exact subtype). You cannot read specific types from `? super`.

**Q2. Why does Java use type erasure for generics? What are its consequences?**
> Type erasure allows generics to be backward-compatible with pre-Java-5 bytecode — raw types still work. Consequence: you cannot do `new T()`, `T.class`, or `instanceof List<String>` at runtime because the type info doesn't exist.

**Q3. How do you make a class immutable? List the required steps.**
> (1) `final` class. (2) `private final` fields. (3) No setters. (4) Defensive copy mutable inputs in constructor. (5) Return copies or unmodifiable views from getters. (6) Validate in constructor so invariants hold from creation.

**Q4. What is the difference between `Collections.unmodifiableList()` and `List.copyOf()`?**
> `unmodifiableList()` returns a view — if the original list is modified, the view changes. `List.copyOf()` returns a snapshot — completely independent of the original. Use `copyOf` when you need true immutability.

**Q5. What does `<T extends Comparable<T>>` mean on a method?**
> T must implement `Comparable<T>`, meaning instances of T can be compared to each other. Required for any generic method that needs to call `compareTo()` or sort elements.

---

## Level 3: Senior (5–8 years)

**Q1. A team is passing `List<User>` deep into a call chain and seeing unexpected mutations. How do you design against this systematically?**
> Return `Collections.unmodifiableList()` or `List.copyOf()` at module boundaries. For internal lists that are mutable, mark them clearly in docs. Use defensive copy at constructor time. Code review rule: any method that returns a collection from internal state should return immutable views. Consider adding SpotBugs/PMD rules to flag returning mutable fields.

**Q2. How does immutability interact with Java's memory model in multi-threaded code?**
> Immutable objects can be safely shared between threads without synchronization because they have no mutable state to race over. Once an immutable object is fully constructed, any thread can read it. The tricky part: the reference to the immutable object must be safely published (via `final` field, `volatile`, or synchronized). An immutable object published via a data race is still unsafe.

**Q3. Explain how Java records handle equals/hashCode differently from regular classes.**
> Records auto-generate `equals()` and `hashCode()` based on all components declared in the record header. Regular classes inherit `Object.equals()` (reference equality) unless explicitly overridden. This makes records natural value objects — two records with the same component values are equal.

---

## Level 4: Staff / Principal (8+ years)

**Q1. How would you design a generic event processing pipeline that is type-safe end to end?**
> Use parameterized event types: `EventHandler<T extends Event>`. Use a registry `Map<Class<?>, EventHandler<?>>`. At dispatch time, use an unchecked cast in one isolated method with `@SuppressWarnings`. The trade-off: you cannot make the registry fully type-safe without extreme complexity; isolate the erasure cast in one place. Better with sealed hierarchies + pattern matching in Java 21.

**Q2. Why does Effective Java recommend preferring generic methods to raw types even for private internal implementations?**
> Even privately, raw types eliminate compile-time checking and push errors to runtime. A generic private method is not more complex to write but catches category errors before tests run. The habit matters because private methods eventually get promoted or copied, bringing their type-safety properties (or lack of) with them.

---

## Level 5: Distinguished Engineer

**Q1. Java generics use erasure while C# generics use reification. What are the concrete performance and expressiveness tradeoffs between the two approaches?**
> Java erasure: backward compatible, no runtime overhead for type checks, but can't create `new T()`, can't inspect type at runtime without extra `Class<T>` parameter. C# reification: JIT generates specialized code per type (e.g., `List<int>` uses actual `int[]` not boxed `Integer[]`) — major performance gain for value types. But reification requires the JIT to compile for each specialization, increasing code size. Java addresses the value-type gap via Project Valhalla's specialized generics (`<T extends __Value>`), targeting the same JIT specialization C# has had since 2002.
