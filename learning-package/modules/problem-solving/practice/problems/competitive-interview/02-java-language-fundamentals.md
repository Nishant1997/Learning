# Competitive & Interview Problems: Java Language Fundamentals

## Problem 1 (Easy): Understanding Pass-by-Value

**Core Concept Test**

What is the output?

```java
public class Test {
    public static void change(int x) {
        x = 20;
    }
    
    public static void main(String[] args) {
        int a = 10;
        change(a);
        System.out.println(a);  // Output?
    }
}
```

**Answer:** 10 (pass-by-value, a is unchanged)

**Follow-up:**

```java
public static void change(int[] arr) {
    arr[0] = 20;
}

int[] a = {10};
change(a);
System.out.println(a[0]);  // Output?
```

**Answer:** 20 (array reference passed, contents modified)

**Interview Point:** Demonstrates understanding of object vs primitive semantics in Java.

---

## Problem 2 (Medium): String Immutability Performance

**Pattern:** String concatenation optimization

Which is faster and why?

```java
// Version 1: String concatenation
String result = "";
for (int i = 0; i < 10000; i++) {
    result += "value";  // Creates new String each iteration
}

// Version 2: StringBuilder
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 10000; i++) {
    sb.append("value");
}
String result = sb.toString();
```

**Complexity:**
- Version 1: O(n²) time, O(n²) space
- Version 2: O(n) time, O(n) space

**Why?** String is immutable. Each `+=` creates new String, copying old content.

---

## Problem 3 (Medium): Equals and HashCode Contract

**Pattern:** Collections behavior

```java
public class Person {
    int id;
    String name;
    
    @Override
    public boolean equals(Object o) {
        return ((Person) o).id == this.id;  // Only compare ID
    }
    
    // Missing hashCode!
}

Person p1 = new Person(1, "Alice");
Person p2 = new Person(1, "Bob");

Set<Person> set = new HashSet<>();
set.add(p1);
set.add(p2);

System.out.println(set.size());  // Expected: 1, Actual: 2 (BUG!)
```

**Issue:** equals() says p1 == p2, but different hashCodes put them in different buckets.

**Fix:**
```java
@Override
public int hashCode() {
    return id;
}
```

**Interview Question:** Why does `hashCode()` need to be consistent with `equals()`?

---

## Problem 4 (Easy): Reference Aliasing Gotcha

**Pattern:** Reference semantics

```java
List<String> a = new ArrayList<>();
a.add("hello");

List<String> b = a;  // Alias, not copy
b.add("world");

System.out.println(a.size());  // Output?
```

**Answer:** 2 (b is reference to same list as a)

**Interview Point:** Clarify sharing vs copying behavior.

---

## Problem 5 (Medium): Overloading vs Overriding

**Pattern:** Method resolution

```java
class Animal {
    public void sound(Animal a) {
        System.out.println("Animal sound");
    }
}

class Dog extends Animal {
    @Override
    public void sound(Animal a) {
        System.out.println("Dog sound");
    }
    
    public void sound(Dog d) {  // Overload
        System.out.println("Dog-specific sound");
    }
}

Animal dog = new Dog();
dog.sound(new Dog());  // Output?
```

**Answer:** "Dog sound" (method resolved at compile time based on Animal type, executed at runtime for Dog)

---

## Problem 6 (Hard): String Pool Behavior

**Pattern:** String optimization nuances

```java
String s1 = "hello";
String s2 = "hello";
String s3 = new String("hello");

System.out.println(s1 == s2);       // true (same pool reference)
System.out.println(s1 == s3);       // false (different objects)
System.out.println(s1.equals(s3));  // true (content equal)

s4 = s3.intern();
System.out.println(s1 == s4);       // true (forced into pool)
```

**Interview**: When would you use `.intern()`? (Memory savings vs performance cost)

---

## Solutions Checklist

- [ ] Java semantics understood (pass-by-value)
- [ ] String optimization choices clear
- [ ] equals/hashCode contract respected
- [ ] Reference vs value distinction clear
- [ ] Compile vs runtime resolution understood
