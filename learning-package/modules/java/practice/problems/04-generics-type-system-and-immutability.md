# Problems: Generics, Type System, and Immutability

## Problem 1 (Medium): PECS Producer-Consumer Wildcards

**Type:** Interview + Working Constraint

**Problem Statement:**
You have a utility that processes collections of different types:

```java
// Your task: make these work with correct wildcards

// 1. Write a method that reads from a collection and can't modify it
public void readFromCollection(Collection<??? > items) {
    for (??? item : items) {
        System.out.println(item);
    }
}

// 2. Write a method that writes to a collection
public void writeToCollection(Collection<???> items) {
    items.add(new Integer(42));  // adds whatever type
}

// 3. Write method that copies from source to dest
public <T> void copy(Collection<??? > source, Collection<??? > dest) {
    for (T item : source) {
        dest.add(item);
    }
}
```

**Challenge:**
- Understand PECS: **P**roducer-**E**xtends, **C**onsumer-**S**uper
- Apply it to make generic code flexible but safe

**Hint:**
```java
Collection<? extends Number>  // producer (read-from)
Collection<? super Integer>   // consumer (write-to)
```

---

## Problem 2 (Hard): Generic Type Erasure Pitfalls

**Type:** Interview Trick + Production Issue

**Problem Statement:**
Explain why this is problematic and write a workaround:

```java
public class Box<T> {
    public void process(List<T> items) {
        if (items instanceof List<String>) {  // ← COMPILER ERROR
            // can't check generic type at runtime
        }
    }
}
```

Questions:
1. Why can't you check `instanceof List<String>`?
2. What workarounds exist?
3. What's the performance/safety tradeoff?

**Production Context:**
A generic serialization library can't determine if a List<T> should be serialized as JSON array or object. Type erasure strikes.

**Solutions to know:**
1. Pass `Class<T>` to constructor (explicit type token)
2. Use Guava's TypeToken
3. Rethink design to avoid the check

---

## Problem 3 (Medium): Design an Immutable Result Type

**Type:** System Design

**Problem Statement:**
Design a Java 21 Record-based generic Result type for APIs:

```java
// Requirements:
// 1. sealed interface Result<T>
// 2. Success(T value) and Failure(Exception error) implementations
// 3. Transform values via map() / flatMap()
// 4. Handle both T and error cases
```

```java
// Usage should be:
Result<User> userResult = api.getUser(id);
Result<String> nameResult = userResult
    .map(user -> user.getName())
    .flatMap(name -> validateName(name));
```

**Design constraints:**
- Immutable and serializable
- Clear success/failure distinction
- Composable via map/flatMap
- Better than Optional or throwing exceptions

---

## Problem 4 (Medium): Type-Safe Heterogeneous Container

**Type:** Interview Design Question

**Problem Statement:**
Design a class that stores different types of configuration values, retrievable by type-safe key:

```java
// End goal: type-safe access
ConfigRegistry config = new ConfigRegistry();
config.set(ConfigKey.ofType(String.class, "database.host"), "localhost");
config.set(ConfigKey.ofType(Integer.class, "database.port"), 5432);

String host = config.get(ConfigKey.ofType(String.class, "database.host"));
Integer port = config.get(ConfigKey.ofType(Integer.class, "database.port"));
```

**Hints:**
- Use `Class<T>` as a type token
- Store in `Map<Class<?>, Object>` internally
- Cast safely on retrieval using the Class object

---

## Problem 5 (Hard): Generic Wildcards in Complex Hierarchies

**Type:** Interview

**Problem Statement:**
Given a class hierarchy, write methods with correct wildcard bounds:

```java
class Animal { }
class Dog extends Animal { }
class Poodle extends Dog { }

public static ??? processDogs(List<??? > dogs) {
    // Can read dogs as Animal
    for (Animal a : dogs) { }
    
    // But can't write Dog to it
    // dogs.add(new Dog());  // ← Should be compile error
}

public static void feedAnimals(List<??? > animals) {
    // Only write to this list, don't read animal-specific behavior
    animals.add(new Dog());
}
```

**Challenge:**
- Understand when to use wildcard vs type variable
- Know contravariance tradeoffs
- Explain why the bounds matter

---

## Solutions Checklist

- [ ] Generic syntax correct (no raw types)
- [ ] Wildcard bounds applied correctly (PECS rule)
- [ ] Type erasure implications discussed
- [ ] Immutability enforced in code
- [ ] No unsafe casts
