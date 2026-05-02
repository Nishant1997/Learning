# Exception Handling and Resilience — Production Use Cases and Debugging

---

## Real Disasters Caused by Poor Exception Handling

### Disaster 1: Swallowed Exception Hides Data Corruption

**Story:** An e-commerce service was silently losing order line items for months. Revenue reports were wrong but nobody could reproduce the bug.

```java
// BUG found after 3 months
public void saveOrderItems(Order order) {
    for (OrderItem item : order.getItems()) {
        try {
            itemRepository.save(item);
        } catch (Exception e) {
            // swallowed — developer thought items always saved
            // reality: occasional constraint violations on DB, items silently skipped
        }
    }
}
```

**Detection:** Only findable via log analysis or DB record counts. Query revealed: order table had 50K orders, order_item table had only 43K associated items.

**Fix:**
```java
public void saveOrderItems(Order order) {
    List<Exception> failures = new ArrayList<>();
    for (OrderItem item : order.getItems()) {
        try {
            itemRepository.save(item);
        } catch (DataAccessException e) {
            failures.add(new ItemSaveException("Failed to save item " + item.getId() + " for order " + order.getId(), e));
            log.error("Failed to save order item: orderId={}, itemId={}", order.getId(), item.getId(), e);
        }
    }
    if (!failures.isEmpty()) {
        // rollback the whole order, or throw alerting customer support
        throw new PartialOrderSaveException(order.getId(), failures);
    }
}
```

---

### Disaster 2: Missing Root Cause Causes 5-Hour Outage

**Story:** Payment service failing. Error in dashboard: `"PaymentException: Payment failed"`. No stack trace. On-call engineer spent 4 hours guessing.

```java
// BUG: root cause stripped
public PaymentResult charge(CardDetails card, Money amount) {
    try {
        return gateway.charge(card.getToken(), amount.getAmount());
    } catch (GatewayException e) {
        throw new PaymentException("Payment failed");  // LOSES the GatewayException!
    }
}
```

**Root cause** (found after hours): SSL certificate on gateway had expired. `GatewayException` contained `SSLHandshakeException`. But since it was swallowed, nobody saw it.

**Fix:**
```java
} catch (GatewayException e) {
    throw new PaymentException("Payment failed: gateway=" + gateway.getName() + 
                               ", orderId=" + context.getOrderId(), e);  // chain!
}
```

Next outage with this: engineer sees `PaymentException caused by: SSLHandshakeException certificate expired` — identified in 2 minutes.

---

### Disaster 3: Resource Leak Causes Connection Pool Exhaustion

**Story:** Service worked for 2 hours, then all requests started timing out with "Cannot acquire connection from pool".

```java
// BUG: connection not closed on exception
public void processRecord(String id) throws IOException {
    Connection conn = dataSource.getConnection();
    PreparedStatement stmt = conn.prepareStatement("SELECT * FROM records WHERE id=?");
    stmt.setString(1, id);
    ResultSet rs = stmt.executeQuery();
    processResults(rs);
    rs.close();
    stmt.close();
    conn.close();  // NEVER REACHED if processResults() throws
}
```

After 2 hours, all 50 connection pool slots were occupied by leaked connections.

**Fix:**
```java
public void processRecord(String id) throws SQLException {
    try (Connection conn = dataSource.getConnection();
         PreparedStatement stmt = conn.prepareStatement("SELECT * FROM records WHERE id=?")) {
        stmt.setString(1, id);
        try (ResultSet rs = stmt.executeQuery()) {
            processResults(rs);
        }
    }  // all three auto-closed in reverse order, even on exception
}
```

---

## Production Resilience Patterns

### Pattern 1: Retry With Exponential Backoff

```java
public <T> T withRetry(Callable<T> operation, int maxAttempts) {
    int attempt = 0;
    while (true) {
        try {
            return operation.call();
        } catch (TransientException e) {     // only retry transient errors
            attempt++;
            if (attempt >= maxAttempts) throw new MaxRetriesExceededException(e);
            long delay = (long) Math.pow(2, attempt) * 100;  // 200ms, 400ms, 800ms
            Thread.sleep(delay);
        } catch (PermanentException e) {
            throw e;  // don't retry permanent failures
        }
    }
}

// Usage
Order order = withRetry(() -> orderService.submit(request), 3);
```

Distinguish **transient** (network timeout, rate limit) from **permanent** (invalid input, auth failure) — only retry transient.

---

### Pattern 2: Circuit Breaker

```java
public class CircuitBreaker {
    private enum State { CLOSED, OPEN, HALF_OPEN }

    private State state = State.CLOSED;
    private int failureCount = 0;
    private Instant openedAt;
    private static final int THRESHOLD = 5;
    private static final Duration RESET_TIMEOUT = Duration.ofSeconds(30);

    public <T> T call(Callable<T> operation) throws Exception {
        if (state == State.OPEN) {
            if (Duration.between(openedAt, Instant.now()).compareTo(RESET_TIMEOUT) < 0) {
                throw new CircuitBreakerOpenException("Circuit is OPEN — fast failing");
            }
            state = State.HALF_OPEN;  // allow one probe
        }

        try {
            T result = operation.call();
            onSuccess();
            return result;
        } catch (Exception e) {
            onFailure();
            throw e;
        }
    }

    private void onSuccess() { failureCount = 0; state = State.CLOSED; }
    private void onFailure() {
        failureCount++;
        if (failureCount >= THRESHOLD) { state = State.OPEN; openedAt = Instant.now(); }
    }
}
```

**When to use:** Protect your service from hammering a failing downstream dependency. Once the dependency is failing, fast-fail all calls and let it recover.

---

### Pattern 3: Exception Enrichment at Service Boundaries

```java
// Outbound HTTP client with context enrichment
public class OrderServiceClient {
    public Order getOrder(Long id) {
        try {
            return httpClient.get("/orders/" + id, Order.class);
        } catch (HttpClientException e) {
            if (e.getStatusCode() == 404) {
                throw new OrderNotFoundException(id, e);
            }
            throw new OrderServiceUnavailableException(
                "OrderService returned " + e.getStatusCode() + " for orderId=" + id, e);
        } catch (ConnectException e) {
            throw new OrderServiceUnavailableException("Cannot connect to OrderService", e);
        }
    }
}
```

Callers of `OrderServiceClient` only deal with domain exceptions. Infrastructure exceptions are wrapped and contextualized.

---

## Debugging Exception Issues

### How to Find Swallowed Exceptions

Search your codebase:
```bash
# Find empty catch blocks
grep -rn "catch.*{" src/ | grep -A1 "catch" | grep "^[[:space:]]*}"

# Find catches with no log or rethrow
# Better: use static analysis tools
# - SonarQube rule: squid:S108 "Nested blocks of code should not be left empty"
# - PMD rule: EmptyCatchBlock
```

### How to Trace Exception Through Multiple Services

Use MDC (Mapped Diagnostic Context) with a correlation ID:

```java
// In inbound filter/interceptor:
String correlationId = request.getHeader("X-Request-ID");
if (correlationId == null) correlationId = UUID.randomUUID().toString();
MDC.put("requestId", correlationId);

// Now all log statements in this thread include requestId automatically
// When exception thrown: "ERROR [requestId=abc-123] Payment failed: ..."

// Propagate to downstream services:
httpClient.header("X-Request-ID", MDC.get("requestId"));
```

---

## Learn More
- [Circuit Breaker Pattern — Martin Fowler](https://martinfowler.com/bliki/CircuitBreaker.html)
- [Resilience4j — Circuit Breaker, Retry (popular library)](https://resilience4j.readme.io/)
- [Exception Anti-Patterns — DZone](https://dzone.com/articles/java-exception-handling-anti-patterns)
- [Best Practices for Exception Logging — Baeldung](https://www.baeldung.com/java-exceptions-logging)
