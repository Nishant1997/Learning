# Production & Real-World Problems: Java Language Fundamentals

## Problem 1 (Medium): String Concatenation in Log Pipeline

**Real Scenario:** Payment service logging

```java
// High-volume logging code (ran 1M times/second)
public void logPaymentAttempt(Payment p) {
    String log = "Payment: " + p.id + " Amount: " + p.amount + 
                 " Status: " + p.status + " Time: " + System.currentTimeMillis();
    logger.info(log);
}

// Result: 40% CPU spent in String concatenation!
```

**Production Impact:**
- Latency: +50ms per request
- CPU: 40% overhead
- GC pauses: 200ms every 5 seconds

**Questions:**
1. Identify bottleneck: string concatenation
2. How to fix? (StringBuilder, structured logging)
3. Measure impact of fix

**Solution:**
```java
logger.info("Payment id={} amount={} status={}", p.id, p.amount, p.status);
// Logging framework uses StringBuilder internally
```

---

## Problem 2 (Hard): Reference Aliasing Bug in Cache Corruption

**Real Scenario:** Distributed cache with mutable objects

```java
public class UserCache {
    private Map<String, User> cache = new ConcurrentHashMap<>();
    
    public User getUser(String id) {
        return cache.get(id);  // Returns reference to cached object
    }
    
    public void cacheUser(String id, User user) {
        cache.put(id, user);
    }
}

// Client code:
User u = cache.getUser("123");
u.balance = 0;  // Modifies cached object!

// Another request gets corrupted data
User u2 = cache.getUser("123");
System.out.println(u2.balance);  // 0 instead of actual balance
```

**Production Impact:**
- Data corruption: users see wrong balance
- Cascading failures: payments decline incorrectly
- Revenue impact: customers stop using service

**Fix:**
```java
return new User(cache.get(id));  // Deep copy
// or
return Collections.unmodifiableMap(cache.get(id));
```

---

## Problem 3 (Medium): Equals/HashCode Bug in Deduplication

**Real Scenario:** Payment deduplication service

```java
public class Transaction {
    long id;
    String userId;
    double amount;
    long timestamp;
    
    @Override
    public boolean equals(Object o) {
        Transaction t = (Transaction) o;
        return t.id == this.id;  // Only check ID
    }
    
    // Missing hashCode override
}

Set<Transaction> dedup = new HashSet<>();
dedup.add(new Transaction(1, "user1", 100.0, 100));
dedup.add(new Transaction(1, "user1", 100.0, 101));  // Same ID, still added?
```

**Issue:** Without consistent hashCode, duplicate transactions get added, causing double-charges.

**Real Incident:** 
Stripe had a bug where duplicate transaction detection failed, charging customers twice during outage recovery.

**Fix:** Implement both equals and hashCode consistently.

---

## Problem 4 (Hard): String Pool Explosion in Distributed Cache

**Real Scenario:** Caching API responses

```java
public void cacheResponse(String userId, String response) {
    // Response is JSON with many repeated strings: {"name":"...", "id":"..."}
    cache.put(userId + "_response", response);  // 1M users × 10KB = 10GB
}

// After 1 month: String pool bloated with duplicate strings
// String.intern() causes: GC pauses, memory fragmentation
```

**Production Impact:**
- GC pause time: 5 seconds every hour
- Memory: Can't garbage collect due to pool
- Restart cycle: Every 8 hours to recovery

**Question:** How to prevent string pool explosion while caching?

**Solution:** Disable interning for cache values, compress duplicated strings.

---

## Problem 5 (Hard): Pass-by-Value Causing Data Inconsistency

**Real Scenario:** Transaction handler

```java
public class TransactionProcessor {
    public void processTransaction(int[] balances, int accountId, int amount) {
        balances[accountId] -= amount;  // Modifies array (pass-by-reference semantics)
    }
    
    // But primitives passed by value can cause issues with status tracking
    public boolean transferMoney(int amount, int status) {
        status = COMPLETED;  // Only changes local copy
        return status == COMPLETED;  // Always true
    }
}

// Callers expect status to be modified but it wasn't
```

**Real Impact:** Concurrent transfers see wrong status, causing money to vanish from accounts.

---

## Problem 6 (Medium): Performance Degradation from Overloading Resolution

**Real Scenario:** REST API overload confusion

```java
@RestController
public class PaymentController {
    @PostMapping
    public void processPayment(Payment payment) { }
    
    @PostMapping
    public void processPayment(PaymentDTO dto) { }  // Overload
    
    // Spring MVC confused, deserialization fails sometimes
    // Different overload called based on Content-Type header
}

// Intermittent bugs: method resolution changes based on runtime conditions
```

**Production Story:** Netflix had API clients randomly hit wrong overload, returning wrong data format, breaking mobile app.

---

## Solutions Checklist

- [ ] String concatenation optimized
- [ ] Reference aliasing risks identified
- [ ] equals/hashCode contract implemented
- [ ] Caching strategy doesn't corrupt data
- [ ] Method overloading ambiguity resolved
- [ ] Performance benchmarked at production scale
