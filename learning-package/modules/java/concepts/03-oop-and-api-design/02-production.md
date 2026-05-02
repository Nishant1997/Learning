# OOP and API Design — Production Use Cases and Debugging

---

## When Design Pays Off in Production

### Scenario 1: The God Class Anti-Pattern (And How to Break It)

**Before — one class doing everything:**
```java
public class UserService {
    // authentication
    public boolean login(String username, String password) { ... }
    public void logout(String sessionId) { ... }

    // profile management
    public User getProfile(Long userId) { ... }
    public void updateEmail(Long userId, String email) { ... }
    public void uploadAvatar(Long userId, byte[] image) { ... }

    // billing
    public Invoice getInvoice(Long userId, int month) { ... }
    public void chargeCard(Long userId, BigDecimal amount) { ... }

    // notifications
    public void sendWelcomeEmail(User user) { ... }
    public void sendPasswordResetEmail(String email) { ... }
}
```

**Problem signs:** 3000-line class, 20+ constructor parameters, every team touches it, merge conflicts daily.

**Decomposed:**
```java
class AuthService       { ... }  // login, logout, token validation
class UserProfileService{ ... }  // profile CRUD, avatar upload
class BillingService    { ... }  // invoices, card charging
class NotificationService{ ... } // email, SMS, push
```

**Production impact:** After decomposition at one company, average PR size dropped 40%, and incident response time dropped 60% because engineers could isolate changes to one service.

---

### Scenario 2: Liskov Substitution Violation Causes Production Bug

**The hierarchy:**
```java
class Rectangle {
    protected int width, height;
    public void setWidth(int w) { this.width = w; }
    public void setHeight(int h) { this.height = h; }
    public int area() { return width * height; }
}

class Square extends Rectangle {
    @Override
    public void setWidth(int w) { this.width = this.height = w; }   // keeps square invariant

    @Override
    public void setHeight(int h) { this.width = this.height = h; }  // keeps square invariant
}
```

**The bug:**
```java
void resize(Rectangle r) {
    r.setWidth(5);
    r.setHeight(10);
    assert r.area() == 50;  // passes for Rectangle, FAILS for Square (area = 100, not 50)
}
```

`Square` violates LSP — a `Square` cannot be used wherever a `Rectangle` is expected without breaking behavior. The classic fix: don't inherit if you can't honor the parent's contract.

**Fix:** Use composition, or separate types that don't inherit:
```java
interface Shape { int area(); }
record Rectangle(int width, int height) implements Shape {
    public int area() { return width * height; }
}
record Square(int side) implements Shape {
    public int area() { return side * side; }
}
```

---

### Scenario 3: Interface Segregation Prevents Unnecessary Dependencies

**Problem:** A single `DataStore` interface forces all implementors to support operations they don't have.

```java
interface DataStore {
    <T> T get(String key, Class<T> type);
    void put(String key, Object value);
    void delete(String key);
    List<String> listKeys(String prefix);
    void backup(Path dest);         // not all stores support this!
    void replicate(String host);    // definitely not all!
}
```

An in-memory test double must implement `backup()` and `replicate()` with `throw new UnsupportedOperationException()`. Any caller using `DataStore` is surprised at runtime.

**Fix — segregated interfaces:**
```java
interface Readable  { <T> T get(String key, Class<T> type); }
interface Writable  { void put(String key, Object v); void delete(String key); }
interface Listable  { List<String> listKeys(String prefix); }
interface Backupable{ void backup(Path dest); }

class RedisStore     implements Readable, Writable, Listable { ... }
class InMemoryStore  implements Readable, Writable { ... }   // no backup needed
class S3ArchiveStore implements Readable, Listable, Backupable { ... }
```

---

## Common OOP Anti-Patterns in Production Codebases

### Anti-Pattern: Returning `null` Instead of Using Optional/Exceptions

```java
// Caller must always remember to check null — easily forgotten
public User findUser(Long id) {
    return database.findById(id);  // returns null if not found
}

// Everywhere in callers:
User user = findUser(id);
if (user == null) { ... }  // if you forget this line — NullPointerException in production

// Better: make the absence explicit
public Optional<User> findUser(Long id) {
    return Optional.ofNullable(database.findById(id));
}

// Or throw a domain exception if absence is unexpected
public User requireUser(Long id) {
    return Optional.ofNullable(database.findById(id))
        .orElseThrow(() -> new UserNotFoundException(id));
}
```

---

### Anti-Pattern: Leaking Mutable Internal Collections

```java
// Bug: caller can modify internal list
public class Order {
    private List<OrderItem> items = new ArrayList<>();

    public List<OrderItem> getItems() {
        return items;  // LEAKS MUTABLE REFERENCE
    }
}

// Elsewhere:
order.getItems().add(new OrderItem(...));  // bypasses business rules — order now inconsistent!

// Fix 1: return unmodifiable view
public List<OrderItem> getItems() {
    return Collections.unmodifiableList(items);
}

// Fix 2: return copy (if callers may store it)
public List<OrderItem> getItems() {
    return new ArrayList<>(items);
}
```

---

### Anti-Pattern: Deep Inheritance for Code Reuse

**Signs:**
```
BaseEntity
  └── AbstractService
        └── AbstractCrudService
              └── AbstractCrudServiceWithAudit
                    └── UserService
```

- Every change to `AbstractService` can break `UserService`
- Can't reuse behavior from multiple inheritance branches
- Code navigation requires jumping 5 levels to understand what's happening

**Fix:** Move shared behavior to helper/utility classes or use traits-style composition via interfaces with default methods.

---

## Debugging Design Problems in Code Review

### Signals That a Class Violates SRP:
- Class name contains "And", "Manager", "Util", "Helper" with multiple unrelated domains
- Constructor takes 8+ parameters
- Class has 20+ public methods

### Signals That an API Is Too Coupled to Implementation:
- Return types are concrete classes not interfaces (e.g., `ArrayList` instead of `List`)
- Constructor creates its own dependencies instead of accepting them
- Class can't be tested without spinning up a database

### How to Test-Driven Design Enforces Good OOP:
If writing a unit test for a class is hard (requires real database, network, 10 mocks), the class likely violates SRP or DIP. Good OOP design is naturally testable in isolation.

---

## Learn More
- [LSP Violation Examples — Baeldung](https://www.baeldung.com/java-liskov-substitution-principle)
- [Tell Don't Ask Principle — Martin Fowler](https://martinfowler.com/bliki/TellDontAsk.html)
- [Anti-Patterns in OOP — DZone](https://dzone.com/articles/most-common-oop-mistakes)
- [Refactoring to Patterns — Joshua Kerievsky (book)](https://www.industriallogic.com/xp/refactoring/)
