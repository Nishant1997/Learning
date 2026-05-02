# Java Language Fundamentals — Production Use Cases and Debugging

---

## Real Bugs Caused by Fundamentals Misunderstanding

### Bug 1: String Comparison With `==` in Production

**Story:** A financial services application was routing payments based on a payment type string. Works perfectly in staging. Fails randomly in production.

```java
// Bug: works in staging (string pool) fails in production (different JVM path)
public BigDecimal getFee(String paymentType) {
    if (paymentType == "WIRE") {         // BUG: reference comparison
        return BigDecimal.valueOf(25.00);
    } else if (paymentType == "ACH") {
        return BigDecimal.valueOf(2.50);
    }
    return BigDecimal.ZERO;   // returns 0 for ALL types in production!
}
```

**Why it "worked" in staging:** When `paymentType` was a compile-time literal, the JVM interned the string, making `==` succeed. In production, `paymentType` came from a database `ResultSet.getString()` → new `String` object each time.

**Fix:**
```java
public BigDecimal getFee(String paymentType) {
    if ("WIRE".equals(paymentType)) {    // null-safe and correct
        return BigDecimal.valueOf(25.00);
    } else if ("ACH".equals(paymentType)) {
        return BigDecimal.valueOf(2.50);
    }
    return BigDecimal.ZERO;
}

// Better still: use enum
public BigDecimal getFee(PaymentType type) {  // enum — no string comparison at all
    return switch (type) {
        case WIRE -> BigDecimal.valueOf(25.00);
        case ACH ->  BigDecimal.valueOf(2.50);
    };
}
```

---

### Bug 2: Pass-By-Value Misunderstanding Corrupts Data

**Story:** An order processing system modifies orders through a helper method, expecting the original order to be untouched.

```java
// Developer thinks: "I'm passing it into modify(), and I don't want to change the original"
public void processOrder(Order order) {
    Order copy = order;  // BUG: this is NOT a copy — it's a second reference to the same object
    modify(copy);        // mutates the same heap object!
    
    // Now `order` shows modified values — the "copy" was just an alias
    auditService.record(order);  // records modified values, not originals
}

private void modify(Order o) {
    o.setStatus(OrderStatus.PROCESSING);  // mutates the shared object!
}
```

**Fix — actually copy:**
```java
public void processOrder(Order order) {
    Order snapshot = order.deepCopy();  // defensive copy
    modify(order);
    auditService.record(snapshot);  // records original
}
```

**Or use records (Java 16+)** — immutable by default, making the issue impossible:
```java
public record Order(String id, OrderStatus status, BigDecimal amount) {
    public Order withStatus(OrderStatus newStatus) {
        return new Order(id, newStatus, amount);  // returns new instance
    }
}
```

---

### Bug 3: equals/hashCode Missing → Silent Data Loss

**Story:** A caching system used custom `UserId` objects as keys. Cache appeared to work but every lookup missed.

```java
public class UserId {
    private final String value;
    
    // equals overridden correctly
    @Override
    public boolean equals(Object o) {
        return o instanceof UserId && value.equals(((UserId) o).value);
    }
    
    // hashCode NOT overridden — uses Object.hashCode() which is based on memory address
    // Two UserId("abc") objects have equal() = true but different hashCode!
}

// In the cache:
Map<UserId, UserProfile> cache = new HashMap<>();
cache.put(new UserId("user-123"), profile);

// Later:
cache.get(new UserId("user-123"));  // null! different object → different bucket
```

**Fix:** Always override both together. Use `Objects.hash()`:
```java
@Override
public int hashCode() {
    return Objects.hash(value);  // consistent with equals
}
```

**Detection:** Run `mvn verify` with a custom PMD/Checkstyle rule or use Sonar. The rule "override equals but not hashCode" is a built-in check in most static analyzers.

---

### Bug 4: StringBuilder vs String in a Hot Path

**Story:** A report generation service was hitting 30-second timeouts generating 1MB HTML reports.

```java
// BUG: O(n²) string concatenation in a loop
public String generateReport(List<Order> orders) {
    String html = "<table>";
    for (Order order : orders) {   // 50,000 orders
        html += "<tr><td>" + order.getId() + "</td></tr>";  // 50K new strings!
    }
    html += "</table>";
    return html;
}
```

**Profile with JFR:** showed 95% of time in `String.concat()` / `System.arraycopy()` (string copying).

**Fix:**
```java
public String generateReport(List<Order> orders) {
    StringBuilder html = new StringBuilder(orders.size() * 100);  // pre-size
    html.append("<table>");
    for (Order order : orders) {
        html.append("<tr><td>").append(order.getId()).append("</td></tr>");
    }
    html.append("</table>");
    return html.toString();
}
// Result: 30 seconds → 0.4 seconds
```

---

## Debugging Techniques for Fundamentals Issues

### How to Confirm `==` vs `.equals()` Bug

```java
// Add to any suspicious comparison:
String a = someMethod();
String b = "expected";
System.out.println("Same ref: " + (a == b));
System.out.println("Same content: " + a.equals(b));
System.out.println("a identity: " + System.identityHashCode(a));
System.out.println("b identity: " + System.identityHashCode(b));
```

### How to Find Missing hashCode in a Map

```java
UserId key1 = new UserId("abc");
UserId key2 = new UserId("abc");
System.out.println("equals: " + key1.equals(key2));           // true
System.out.println("hashCode match: " + (key1.hashCode() == key2.hashCode()));  // false if broken
```

### How to Detect String Concat in Hot Path

1. Enable JFR: `jcmd <PID> JFR.start duration=30s filename=report.jfr`
2. Open in JDK Mission Control
3. Filter by Method Profiling → look for `String.concat` or `AbstractStringBuilder.append`
4. If `String.concat` dominates → refactor to `StringBuilder`

---

## Patterns You'll Encounter in Real Codebases

### Null-Safe Comparison Pattern
```java
// Fragile: if s is null, NullPointerException
if (s.equals("expected")) { }

// Safe pattern 1: constant first
if ("expected".equals(s)) { }

// Safe pattern 2: Objects.equals (both-null safe)
if (Objects.equals(s, expected)) { }
```

### DefensiveCopy Pattern
```java
public class UserPreferences {
    private final List<String> roles;

    public UserPreferences(List<String> roles) {
        this.roles = new ArrayList<>(roles);  // defensive copy on input
    }

    public List<String> getRoles() {
        return Collections.unmodifiableList(roles);  // unmodifiable view on output
    }
}
```

### Record for Simple Value Objects (Java 16+)
```java
// Records: immutable, auto-equals/hashCode/toString, no boilerplate
public record Point(int x, int y) {}
public record Money(BigDecimal amount, Currency currency) {}

Point p1 = new Point(1, 2);
Point p2 = new Point(1, 2);
System.out.println(p1.equals(p2));  // true — record generates correct equals()
```

---

## Learn More
- [Java String — Oracle API Docs](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/String.html)
- [Records in Java 16+ — Baeldung](https://www.baeldung.com/java-record-keyword)
- [Immutable Objects — Effective Java (Item 17)](https://www.oreilly.com/library/view/effective-java-3rd/9780134686097/)
- [String Interning — Baeldung](https://www.baeldung.com/string/intern)
