# Logging Best Practices — Training

---

## Why Logging Matters

Logging is your only window into production behavior after a deployment. Poor logging makes bugs take hours to diagnose. Good logging makes problems apparent in minutes by answering: *what happened, when, in what context, and which user/request was affected?*

---

## The Logging Hierarchy

```
TRACE  — extremely fine-grained, rarely used (almost always off)
DEBUG  — intermediate state, enable only during investigation
INFO   — significant state transitions and service boundaries
WARN   — unexpected but recoverable conditions
ERROR  — failure that prevented a core operation
```

**The practical rule:** If an on-call engineer wakes up at 3am to your alert, is this log entry useful to them? If yes, it's INFO or above. If it's noise, it's DEBUG.

---

## Each Level — When to Use

### ERROR

Something broke and the operation could not complete.

```java
try {
    processPayment(order);
} catch (PaymentGatewayException e) {
    log.error("Payment failed for order {}: {}", order.getId(), e.getMessage(), e);
    // Include: business identifier, message, AND exception object (for stack trace)
}
```

**Do:** include the exception as the last argument — SLF4J will print the full stack trace.
**Don't:** swallow the exception or just log `e.getMessage()` without the stack trace.

---

### WARN

Something unexpected happened but the operation degraded gracefully.

```java
if (retryCount > MAX_RETRIES) {
    log.warn("Max retries reached for task {}. Dropping.", taskId);
    return;
}
```

---

### INFO

Record that something important happened. Service lifecycle and business-level events.

```java
log.info("Service started on port {}. Version: {}", port, APP_VERSION);
log.info("Processing payment for order {} amount: {}", orderId, amount);
log.info("Order {} status changed from {} to {}", orderId, oldStatus, newStatus);
log.info("Request {} completed in {}ms", requestId, elapsed);
```

---

### DEBUG

State values during investigation. Always disabled in production unless actively debugging.

```java
log.debug("Parsed response: {}", parsed);
log.debug("After applying discount, cart total: {}", total);
```

---

## Structured vs Unstructured Logging

### Unstructured (Avoid in Production)

```
2024-01-15 10:30:00 INFO User alice logged in from 192.168.1.1
```

Cannot be queried. "Find all logins from this IP" requires regex on raw text — slow and fragile.

### Structured (Use in Production)

```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "level": "INFO",
  "event": "user_login",
  "userId": "alice-123",
  "ipAddress": "192.168.1.1",
  "durationMs": 45
}
```

Now you can: `SELECT * FROM logs WHERE userId='alice-123' AND event='user_login'` in any log aggregation system (ELK, Datadog, Splunk, CloudWatch).

SLF4J + Logback with JSON encoder outputs structured logs automatically.

---

## What to Log

### Business Context — Who, What, When

```java
log.info("Order creation started",
    "requestId", requestId,
    "customerId", customerId,
    "itemCount", items.size());
```

### State Transitions

```java
log.info("Order status changed",
    "orderId", order.getId(),
    "from", previousStatus,
    "to", newStatus,
    "triggeredBy", actor);
```

### Performance Milestones

```java
long start = System.nanoTime();
Result result = externalService.call(request);
long elapsed = (System.nanoTime() - start) / 1_000_000;

log.info("External service called",
    "service", "InventoryService",
    "operation", "checkStock",
    "durationMs", elapsed);
```

---

## What NOT to Log

### Secrets and Sensitive Data

```java
// BAD: never log credentials, tokens, PII, or payment data
log.debug("Connecting with password: {}", password);
log.info("Processing card: {}", creditCardNumber);
log.info("User SSN: {}", ssn);

// GOOD: log identifiers, not values
log.debug("Connecting to database");
log.info("Processing payment for order {}", orderId);
log.info("Processing customer {}", customerId);
```

### Excessive Volume

```java
// BAD: millions of log entries from a tight loop → I/O bottleneck
for (Item item : millionItems) {
    log.info("Processing item {}", item.getId());  // million logs/sec
}

// GOOD: log at batch level
log.info("Starting batch of {} items", items.size());
// process...
log.info("Batch complete. Processed {}, failed {}", successful, failed);
```

---

## MDC — Correlation IDs for Distributed Tracing

In a distributed system, one user request touches multiple services. Without a shared correlation ID, you can't connect the dots in your logs.

```java
// Set at request entry point (filter/interceptor)
MDC.put("requestId", requestId);
MDC.put("userId", userId);

// Now every log statement in this thread automatically includes requestId and userId
log.info("Processing order {}", orderId);
// Outputs: {..., "requestId": "abc-123", "userId": "u-456", "message": "Processing order 789"}

// CRITICAL: clean up MDC when request ends
try {
    chain.doFilter(request, response);
} finally {
    MDC.clear();  // thread pool reuse — must clean up
}
```

With Logback, add `%X{requestId}` to your pattern to include MDC values in every line.

---

## Logback Configuration

**logback.xml — Production:**

```xml
<configuration>
  <!-- JSON output for log aggregation systems -->
  <appender name="JSON_FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
    <file>logs/app.log</file>
    <encoder class="net.logstash.logback.encoder.LogstashEncoder"/>
    <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
      <fileNamePattern>logs/app.%d{yyyy-MM-dd}.%i.log.gz</fileNamePattern>
      <maxFileSize>100MB</maxFileSize>
      <maxHistory>30</maxHistory>
      <totalSizeCap>3GB</totalSizeCap>
    </rollingPolicy>
  </appender>

  <!-- Plain text for console (development) -->
  <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
    <encoder>
      <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} [%X{requestId}] - %msg%n</pattern>
    </encoder>
  </appender>

  <root level="INFO">
    <appender-ref ref="JSON_FILE"/>
  </root>

  <!-- More verbose for specific packages during debugging -->
  <logger name="com.mycompany.payment" level="DEBUG"/>
</configuration>
```

---

## Learn More
- [SLF4J User Manual — slf4j.org](https://www.slf4j.org/manual.html)
- [Logback Configuration — logback.qos.ch](https://logback.qos.ch/manual/configuration.html)
- [Logstash Logback Encoder — GitHub](https://github.com/logfacade/logstash-logback-encoder)
- [MDC — Mapped Diagnostic Context — Logback Docs](https://logback.qos.ch/manual/mdc.html)
- [Logging Best Practices — Baeldung](https://www.baeldung.com/java-logging-intro)
