# Exception Handling and Resilience — Training

## Why This Matters

Robust software is defined by its failure behavior, not its success path. In production, things always go wrong — network timeouts, corrupt data, disk full, third-party APIs failing. Your exception strategy determines whether failures are debuggable and recoverable, or catastrophic and silent.

---

## Exception Taxonomy

```
Throwable
├── Error           — JVM-level failure (OutOfMemoryError, StackOverflowError)
│                     Don't catch these — JVM state may be corrupted
└── Exception
    ├── RuntimeException (and subclasses)  — Unchecked exceptions
    │   ├── NullPointerException
    │   ├── IllegalArgumentException
    │   ├── IllegalStateException
    │   └── IndexOutOfBoundsException
    └── IOException (and other checked)    — Checked exceptions
        ├── FileNotFoundException
        └── SQLException
```

---

## Checked vs Unchecked — When to Use Each

| | Checked | Unchecked |
|---|---|---|
| **Caller can** | Recover meaningfully | Usually can't recover |
| **Represents** | Expected failure at boundaries | Programming error or bug |
| **Examples** | `IOException`, `SQLException` | `NullPointerException`, `IllegalArgumentException` |
| **Declared with** | `throws` in signature | No declaration needed |

```java
// Checked: caller should handle file-not-found, it's a predictable boundary failure
public Config loadConfig(Path path) throws IOException {
    return Files.readString(path);
}

// Unchecked: null arg is a programming bug, not a recoverable condition
public void processOrder(Order order) {
    Objects.requireNonNull(order, "order must not be null");  // IllegalArgumentException
    ...
}
```

**Pragmatic rule:** Prefer unchecked in modern Java. Avoid forcing callers to catch exceptions they have no way to recover from.

---

## Resource Safety — try-with-resources

Any object that implements `AutoCloseable` should be used with try-with-resources, which guarantees `close()` is called even if an exception is thrown.

```java
// WRONG: close() never called if readLine() throws
BufferedReader reader = new BufferedReader(new FileReader("file.txt"));
String line = reader.readLine();
reader.close();  // never reached!

// RIGHT: auto-close guaranteed
try (BufferedReader reader = new BufferedReader(new FileReader("file.txt"))) {
    String line = reader.readLine();
}  // close() called here even if readLine() threw

// Multiple resources — closed in reverse order
try (InputStream in  = new FileInputStream("src.txt");
     OutputStream out = new FileOutputStream("dst.txt")) {
    in.transferTo(out);
}
```

---

## Exception Chaining — Preserve Root Cause

When you catch a low-level exception and re-throw a higher-level one, always chain the original.

```java
// LOSES root cause — the IOException is gone
public List<Order> loadOrders(Path file) {
    try {
        return parseCsv(Files.readString(file));
    } catch (IOException e) {
        throw new OrderLoadException("Failed to load orders");  // root cause lost!
    }
}

// Stack trace will not contain the IOException — debugging nearly impossible

// PRESERVES root cause
public List<Order> loadOrders(Path file) {
    try {
        return parseCsv(Files.readString(file));
    } catch (IOException e) {
        throw new OrderLoadException("Failed to load orders from " + file, e);  // chain!
    }
}
```

---

## Exception Translation — Infrastructure to Domain

At service boundaries, convert infrastructure exceptions into domain exceptions. This decouples callers from implementation details.

```java
public class OrderRepository {
    public Order findById(Long id) {
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM orders WHERE id=?", 
                                               ROW_MAPPER, id);
        } catch (EmptyResultDataAccessException e) {
            // Infrastructure exception → domain exception
            throw new OrderNotFoundException(id, e);
        } catch (DataAccessException e) {
            // Infrastructure exception → domain exception
            throw new OrderRepositoryException("Failed to load order " + id, e);
        }
    }
}
```

Callers of `OrderRepository` have no dependency on Spring's `DataAccessException` — they only know domain exceptions.

---

## Anti-Patterns — What Not to Do

### Swallowing Exceptions
```java
// NEVER do this — the error is completely hidden
try {
    processOrder(order);
} catch (Exception e) {
    // nothing! bug buried in silence
}

// At minimum, log it
} catch (Exception e) {
    log.error("Failed to process order {}", order.getId(), e);
    throw e;  // or re-throw as domain exception
}
```

### Catching Too Broadly
```java
// Too broad: catches programming errors (NPE, IndexOutOfBounds)
// that should propagate to fix the root bug
try {
    processOrder(order);
} catch (Exception e) {  // catches RuntimeExceptions you should NOT handle
    log.warn("Error");
}

// Better: only catch what you can meaningfully handle
try {
    orderService.submit(order);
} catch (OrderValidationException e) {
    return ResponseEntity.badRequest().body(e.getMessage());
} catch (PaymentDeclinedException e) {
    return ResponseEntity.status(402).body("Payment declined");
}
// RuntimeExceptions propagate to the global error handler
```

### Using Exceptions for Control Flow
```java
// WRONG: exceptions as business logic control flow — expensive and semantically wrong
try {
    int value = Integer.parseInt(input);
    return value;
} catch (NumberFormatException e) {
    return -1;  // using exception for expected path!
}

// RIGHT: check first
if (input.matches("\\d+")) {
    return Integer.parseInt(input);
}
return -1;
```

---

## Adding Observability Context to Errors

On catch, add identifiers that help you find the failing request in logs:

```java
try {
    return paymentGateway.charge(order.getPaymentMethod(), order.getTotal());
} catch (GatewayException e) {
    throw new PaymentException(
        "Payment failed for orderId=" + order.getId() + 
        ", customerId=" + order.getCustomerId() +  // business context
        ", gateway=" + paymentGateway.getName(),   // infrastructure context
        e);
}
```

---

## Learn More
- [Exception Handling in Java — Baeldung](https://www.baeldung.com/java-exceptions)
- [Checked vs Unchecked Exceptions — Baeldung](https://www.baeldung.com/java-checked-unchecked-exceptions)
- [Try-with-resources — Baeldung](https://www.baeldung.com/java-try-with-resources)
- [Effective Java Items 69–77: Exceptions](https://www.oreilly.com/library/view/effective-java-3rd/9780134686097/)
