# Competitive & Interview Problems: Generics and Type System

## Problem 1 (Medium): PECS - Producer Extends, Consumer Super

**Pattern:** Wildcard bounds

```java
public class Stack<T> {
    public void pushAll(Iterable<? extends T> src) {  // Producer
        for (T item : src) push(item);
    }
    
    public void popAll(Collection<? super T> dst) {   // Consumer
        while (!isEmpty()) dst.add(pop());
    }
}

// Usage:
Stack<Integer> intStack = new Stack<>();
Iterable<Integer> src = Arrays.asList(1, 2, 3);
intStack.pushAll(src);  // Works

Collection<Object> dst = new ArrayList<>();
intStack.popAll(dst);   // Works: Object > Integer
```

**Interview:** Explain why extends vs super matters.

---

## Problem 2 (Medium): Type Erasure Gotchas

**Pattern:** Generics at compile time only

```java
List<String> strings = new ArrayList<>();
List<Integer> integers = new ArrayList<>();

// Runtime: both are List!
System.out.println(strings.getClass() == integers.getClass());  // true!

// Can't do this:
public void process(List<String> list) { }
public void process(List<Integer> list) { }  // Compile error!
```

**Question:** How to work around type erasure if you need runtime info?

---

## Problem 3 (Medium): Generic Result Type

**Pattern:** Type-safe failure handling

```java
public abstract class Result<T> {
    static class Success<T> extends Result<T> {
        final T value;
        Success(T value) { this.value = value; }
    }
    
    static class Failure<T> extends Result<T> {
        final Exception error;
        Failure(Exception error) { this.error = error; }
    }
}

// Usage:
Result<User> result = fetchUser(id);
if (result instanceof Result.Success<User> success) {
    User user = success.value;
}
```

---

## Problem 4 (Medium): Heterogeneous Container with Type Tokens

**Pattern:** Store different types in one collection

```java
public class Container {
    private Map<Class<?>, Object> objects = new HashMap<>();
    
    <T> void put(Class<T> clazz, T object) {
        objects.put(clazz, object);
    }
    
    <T> T get(Class<T> clazz) {
        return clazz.cast(objects.get(clazz));
    }
}

// Usage:
container.put(String.class, "hello");
container.put(Integer.class, 42);

String s = container.get(String.class);  // Type-safe
```

---

## Problem 5 (Hard): Complex Wildcard Bounds

**Pattern:** Advanced generic constraints

```java
public <T extends Comparable<? super T>> void sort(List<T> list) {
    // T must be Comparable to itself or superclass
    Collections.sort(list);
}

Comparable<Object> comp = new String("test");  // String implements Comparable<String>
// This works because String > Comparable<String> satisfies bound
```

---

## Solutions Checklist

- [ ] Wildcard bounds justified
- [ ] Type erasure implications understood
- [ ] Generic methods properly constrained
- [ ] Type safety maintained at compile time
