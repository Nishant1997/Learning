# Problems: Exception Handling and Resilience

## Problem 1 (Medium): Exception Translation at Service Boundaries

**Type:** Production Best Practice

**Problem Statement:**
Your database layer throws `SQLException`. Your API handler catches it. What should the API return?

```java
// Bad approach:
@PostMapping("/orders")
public Order createOrder(@RequestBody OrderRequest req) {
    try {
        return orderService.create(req);
    } catch (SQLException e) {  // ← Wrong exception type
        log.error("Database error", e);
        return null;  // ← Wrong response
    }
}

// Better approach under construction...
```

**Requirements:**
1. Translate `SQLException` to domain exception
2. Preserve root cause (don't lose the original exception)
3. Return appropriate HTTP status
4. Log with enough context for debugging

**Production Context:**
Database exception may leak implementation details (tablename, schema). Users shouldn't see that. Translate to domain concept.

---

## Problem 2 (Easy): try-with-resources vs manual close

**Type:** Fundamentals

**Problem Statement:**
Rewrite without try-with-resources to understand what it does:

```java
// Modern way (try-with-resources)
try (FileInputStream fis = new FileInputStream("file.txt")) {
    byte[] data = fis.readAllBytes();
    process(data);
} catch (IOException e) {
    log.error("Failed to read file", e);
}

// Your task: rewrite with manual try-finally
// What must you do?
```

**Hints:**
- Handle exception during resource creation
- Ensure close is called even on exception
- Handle suppressed exceptions (when close() throws during exception)

---

## Problem 3 (Medium): Resource Leak Detection

**Type:** Production Debugging

**Problem Statement:**
Your service slowly runs out of file handles. Find and fix the leak:

```java
public void processFile(String path) throws IOException {
    FileInputStream fis = new FileInputStream(path);  // ← LEAK
    byte[] data = new byte[1024];
    int bytesRead = fis.read(data);
    
    if (bytesRead == 0) {
        throw new IOException("Empty file");  // Connection never closed!
    }
    
    fis.close();  // Never reached on exception
}
```

**Your task:**
1. Identify the leak
2. Fix using try-with-resources
3. Explain the failure mode at scale

**Real Scenario:**
After 10K requests, service hits ulimit for open files → all subsequent requests fail → p99 latency spikes to timeouts.

---

## Problem 4 (Hard): Circuit Breaker Pattern

**Type:** Resilience Design

**Problem Statement:**
Design a circuit breaker for unreliable external APIs:

```java
// States:
// CLOSED: normal operation
// OPEN: failing, reject all calls immediately
// HALF_OPEN: experimental, let one call through to test recovery

public class CircuitBreaker<T> {
    public T call(Callable<T> operation) throws Exception {
        // 1. If OPEN and timeout not elapsed: throw immediately
        // 2. If HALF_OPEN: allow one call, move to CLOSED or OPEN based on result
        // 3. If CLOSED: execute and track consecutive failures
        // 4. On failure threshold reached: move to OPEN
    }
}
```

**Requirements:**
- Track consecutive failures
- Fail fast when OPEN
- Attempt recovery in HALF_OPEN
- Configurable thresholds and timeouts

**Real Production Use:**
Stripe API down. Without circuit breaker, 10K in-flight requests hang until timeout (30s each). With circuit breaker, failures return in <10ms.

---

## Problem 5 (Medium): Custom Exception Hierarchy

**Type:** Design

**Problem Statement:**
Design exceptions for a payment service:

```java
// Requirements:
// 1. Distinguish user errors (validation) from service errors (timeout)
// 2. Allow customers to retry safely (idempotency key)
// 3. Preserve original cause
// 4. Provide sufficient context for debugging
```

Your task:
- Create exception class hierarchy
- Define which are checked vs unchecked
- Show proper usage in a method
- Explain why each choice

---

## Solutions Checklist

- [ ] Root cause preserved (chaining)
- [ ] Exception type matches situation (checked vs unchecked)
- [ ] Resources always closed (try-with-resources)
- [ ] Context logged with every error
- [ ] Recovering strategy clear
