# Problems: Java Language Fundamentals

## Problem 1 (Easy): Pass-by-Value Mutation Detection

**Type:** Fundamentals + Interview Trick Question

**Problem Statement:**
Predict the output. Explain WHY each line outputs what it does.

```java
public class PassByValue {
    public static void modify(String s) {
        s = s + " world";
    }
    
    public static void modifyArray(int[] arr) {
        arr[0] = 999;
    }
    
    public static void main(String[] args) {
        String greeting = "hello";
        modify(greeting);
        System.out.println(greeting);  // Output?
        
        int[] numbers = {1, 2, 3};
        modifyArray(numbers);
        System.out.println(numbers[0]);  // Output?
    }
}
```

**Expected Output:**
```
hello
999
```

**Why This Matters (Production):**
This confusion causes bugs when developers expect objects to be modified by method calls. In concurrent services, accidental mutations of shared state via method parameters lead to data corruption.

**Follow-up Questions:**
1. Why does String stay "hello" but array becomes {999, 2, 3}?
2. What if we passed a wrapper class like `Integer` vs `int`?
3. How would you safely pass an object if you want to prevent mutation?

---

## Problem 2 (Medium): String Concatenation Performance

**Type:** Production Performance Issue

**Problem Statement:**
Your service is slow. You find this code:

```java
public String buildReport(List<String> lines) {
    String result = "";
    for (String line : lines) {
        result += line + "\n";  // YOUR CODE UNDER REVIEW
    }
    return result;
}
```

Questions:
1. What's the time complexity? Why?
2. If `lines` has 100,000 entries, what's the actual performance impact?
3. How would you fix it?
4. What's safe to do during cleanup?

**Calculation:**
- Each `+=` creates a new String (immutable)
- For n entries: String copy happens 1 + 2 + 3 + ... + n = O(n²) character copies
- At 100,000 lines: 10 billion character copies vs 100,000 with StringBuilder

**Solution Requirement:**
- Write optimized version
- Provide benchmark showing time difference
- Explain trade-offs (null entries, empty strings, max line length)

---

## Problem 3 (Hard): equals() and hashCode() Contract Violation

**Type:** Interview + Production Bug

**Problem Statement:**
Your service crashes with data loss. You traced it to this class:

```java
public class User {
    public String username;
    public String email;
    
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof User)) return false;
        User u = (User) o;
        return username.equals(u.username) && email.equals(u.email);
    }
    
    // NO hashCode() override!
}
```

Questions:
1. What happens when you put User objects in a HashMap?
2. Why would data be lost?
3. Demonstrate the bug with code
4. Write the correct implementation

**Real Scenario:**
Your payment service stores `User → Account` mappings in a cache. Without proper hashCode, lookups fail silently. User's payment history appears lost.

**Hints:**
- Map bucket lookup: first uses hashCode() to find bucket, then uses equals() to find object
- Default hashCode is object identity (based on memory address)
- If equals says two objects are equal, hashCode MUST return same value

---

## Problem 4 (Medium): Reference Aliasing in Collections

**Type:** Production Bug

**Problem Statement:**
You're building a recommendation engine that caches user preferences:

```java
public class PreferenceCache {
    private Map<String, int[]> cache = new HashMap<>();
    
    public void store(String userId, int[] preferences) {
        cache.put(userId, preferences);  // BUG HERE
    }
    
    public int[] retrieve(String userId) {
        return cache.get(userId);        // BUG HERE
    }
}
```

What goes wrong? Write the code that demonstrates the bug:

```java
int[] prefs = {1, 2, 3};
cache.store("alice", prefs);

prefs[0] = 999;  // modifies what?

int[] retrieved = cache.retrieve("alice");
System.out.println(retrieved[0]);  // What's the value? Why?
```

**Fix Requirements:**
1. Identify why this is a bug
2. Write defensive copy version
3. Explain when/why you'd want references vs copies

---

## Problem 5 (Medium): Overloading vs Overriding Confusion

**Type:** Interview

**Problem Statement:**
What gets printed?

```java
class Animal {
    public void sound() { System.out.println("Generic sound"); }
}

class Dog extends Animal {
    @Override
    public void sound() { System.out.println("Woof!"); }
}

public static void main(String[] args) {
    Animal a = new Dog();
    a.sound();  // Output?
    
    List<Animal> animals = Arrays.asList(new Dog(), new Animal());
    for (Animal animal : animals) {
        animal.sound();  // Output?
    }
}
```

Follow-up: How is this different from overloading?

```java
class Printer {
    public void print(String s) { System.out.println("String: " + s); }
    public void print(int i) { System.out.println("Int: " + i); }
}

Printer p = new Printer();
p.print("hello");    // Output?
p.print(42);         // Output?

Object o = "hello";
p.print((String) o); // Output? (requires cast)
```

---

## Problem 6 (Hard): Design a String Pool Simulation

**Type:** System Design

**Problem Statement:**
Java maintains a String pool to save memory. Implement a simplified version:

```java
public class StringPool {
    private Set<String> pool = new HashSet<>();
    
    public String intern(String s) {
        // If s exists in pool, return the pooled version
        // Otherwise add and return
    }
}
```

Requirements:
- `intern()` returns the canonical String reference
- Multiple calls to `intern("hello")` return same object reference
- Implement toString, size(), contains()

**Production Context:**
Memory optimization for services processing millions of API requests with repeated field values (country codes, timezones, status strings).

**Benchmark:**
- Measure memory savings with/without pooling
- Measure intern() lookup time
- Consider tradeoffs

---

## Solutions Checklist

- [ ] Explain mental model (why Java behaves this way)
- [ ] Show code demonstrating the concept
- [ ] Write test case that catches the mistake
- [ ] Reference the JLS (Java Language Specification) section if relevant
- [ ] Production impact clearly stated
