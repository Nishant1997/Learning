# Java Language Fundamentals — Training

## Why This Matters

These fundamentals underpin every bug you'll write and every code review you'll receive. Misunderstanding pass-by-value or `equals` semantics is responsible for a surprising number of production bugs.

---

## Primitive vs Reference Semantics

Java has two categories of types:

| Category | Examples | Stored Where | Assignment Copies |
|---|---|---|---|
| Primitives | `int`, `long`, `double`, `boolean`, `char` | Stack (or inline in heap object) | The value itself |
| References | `String`, `List`, any object | Stack holds ref → Heap holds object | The reference (address), not the object |

```java
int a = 5;
int b = a;   // copies the value 5
b = 10;
System.out.println(a);  // 5 — unchanged, a and b are independent

List<String> list1 = new ArrayList<>();
List<String> list2 = list1;  // copies the reference — both point to same list
list2.add("hello");
System.out.println(list1);   // ["hello"] — both see the mutation
```

**Why it matters:** Forgetting this causes bugs where a method "changes" a collection passed in, and the caller is surprised.

---

## Pass-By-Value (Always — No Exceptions)

Java is always pass-by-value. The value passed is:
- For primitives: the primitive value
- For objects: the **value of the reference** (the address), not the object itself

```java
void increment(int x) {
    x = x + 1;  // modifies the local copy only
}

void addItem(List<String> list) {
    list.add("item");         // mutates the object the reference points to — caller sees this!
    list = new ArrayList<>();  // rebinds local reference — caller is NOT affected
}

int num = 5;
increment(num);
System.out.println(num);  // 5 — unchanged

List<String> myList = new ArrayList<>();
addItem(myList);
System.out.println(myList);  // ["item"] — mutation visible, rebind NOT visible
```

**Memory model:**
```
Stack frame for addItem:
└── list (local) ─────────┐
                           ▼
Stack frame for caller:   [ArrayList on heap]
└── myList ───────────────┘
```

Both `list` (local) and `myList` (caller) point to the same heap object. Mutation through either reference affects that object. Reassigning `list = new ArrayList<>()` only changes which object the local reference points to.

---

## Equality: Reference vs Logical

| Operator | Checks | Returns true when |
|---|---|---|
| `==` | Reference identity | Both variables point to the exact same object |
| `.equals()` | Logical equality | Content equality (if properly overridden) |

```java
String a = "hello";
String b = "hello";
String c = new String("hello");

System.out.println(a == b);       // true  — string pool returns same interned instance
System.out.println(a == c);       // false — c is a new heap object
System.out.println(a.equals(c));  // true  — same content
```

**String pool:** String literals are interned. `"hello" == "hello"` is true because both point to the same interned constant. `new String("hello")` deliberately creates a new object outside the pool.

**Critical rule:** Never use `==` for String (or any object) content comparison. Always use `.equals()`.

### Writing Correct equals/hashCode

The contract:
- Objects that are `equals` **must** have the same `hashCode`
- `hashCode` must be deterministic (same object always returns same value)
- Vice versa is not required: equal hash doesn't imply equal objects

```java
public class Person {
    private final String name;
    private final int age;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;                // same reference: definitely equal
        if (!(o instanceof Person)) return false;  // null-safe, type-safe
        Person p = (Person) o;
        return age == p.age && Objects.equals(name, p.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, age);  // consistent with equals
    }
}
```

**Common mistake:** Override `equals` but forget `hashCode`. Consequence: Two `Person("Alice", 30)` objects are `equals`, but are placed in different `HashMap` buckets → `get()` returns null even though the key is "there."

---

## Strings and Immutability

`String` objects are immutable — every operation creates a new object.

```java
String s = "hello";
s = s + " world";  // creates new String, discards old — "hello" is eligible for GC
```

**String concatenation in loops — the O(n²) trap:**

```java
// Bad: O(n²) — each += creates a new String and copies all previous content
String result = "";
for (int i = 0; i < 10_000; i++) {
    result += "item";  // 10K allocations, each copying more content
}

// Good: O(n) — StringBuilder appends in-place
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 10_000; i++) {
    sb.append("item");
}
String result = sb.toString();  // one final allocation
```

**When to use what:**
- String: immutable, sharable, fine for simple concatenation of few strings
- StringBuilder: mutable, not thread-safe, for building strings in loops
- StringJoiner / `String.join()`: concise for joining with a delimiter

---

## Method Overloading vs Overriding

### Overloading — Compile-Time Dispatch

Same method name, different parameter types. The compiler picks which method to call based on the static type of arguments.

```java
class Formatter {
    public String format(int n)    { return "int: " + n; }
    public String format(double n) { return "double: " + n; }
    public String format(String s) { return "string: " + s; }
}

// Resolved at compile time based on argument type
Formatter f = new Formatter();
f.format(42);      // calls format(int)
f.format(3.14);    // calls format(double)
f.format("hello"); // calls format(String)
```

### Overriding — Runtime Dispatch (Polymorphism)

Same signature in subclass. JVM dispatches to the actual runtime type.

```java
class Shape {
    public double area() { return 0; }
}

class Circle extends Shape {
    private double radius;
    Circle(double r) { this.radius = r; }

    @Override
    public double area() { return Math.PI * radius * radius; }
}

Shape s = new Circle(5);
s.area();  // calls Circle.area() — runtime dispatch
```

**Key difference:** Overloading is resolved by the compiler based on static types. Overriding is resolved at runtime by the actual object's class.

---

## Access Modifiers — Principle of Least Visibility

| Modifier | Accessible From |
|---|---|
| `private` | Only the declaring class |
| (none) package-private | Classes in the same package |
| `protected` | Package + subclasses (anywhere) |
| `public` | Everywhere |

**Rule:** Expose only what callers need. Widen visibility only when justified.

```java
public class BankAccount {
    private double balance;           // hide state — callers can't directly manipulate

    public void deposit(double amount) {   // expose safe operations
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        balance += amount;
    }

    public double getBalance() { return balance; }  // read, but not write
}
```

---

## Common Bugs to Know

| Bug | Description | Fix |
|---|---|---|
| `==` on Strings | Compares references, not content | Use `.equals()` |
| Null `equals` | `null.equals("x")` throws NPE | Use `Objects.equals(a, b)` or `"constant".equals(variable)` |
| Missing `hashCode` | Objects `equals()` but not found in HashMap | Always pair with `equals` |
| Mutating passed reference thinking caller won't see it | They will see it | Document mutating behavior or return new object |
| String concat in loop | O(n²) performance | Use `StringBuilder` |

---

## Learn More
- [Java Language Specification — Oracle](https://docs.oracle.com/javase/specs/jls/se21/html/index.html)
- [String Pool and Interning — Baeldung](https://www.baeldung.com/java-string-pool)
- [equals/hashCode Contract — Baeldung](https://www.baeldung.com/java-equals-hashcode-contracts)
- [Pass by Value vs Reference — Baeldung](https://www.baeldung.com/java-pass-by-value-or-pass-by-reference)
