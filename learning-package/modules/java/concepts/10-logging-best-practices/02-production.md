# Logging Best Practices — Production Use Cases and Debugging

---

## Incident 1: "It Works in Staging" — Missing Context in ERROR Log

**Service:** Order processing. **Symptom:** Random order failures reported by customers, no pattern visible.

**Original (bad) log:**
```
ERROR - Order processing failed
```

On-call engineer woke up to 47 of these. No order ID, no customer ID, no exception, no stack trace. Complete dead end.

**Investigation (2 hours wasted):**
- Had to grep through thread dumps
- Reconstructed order IDs from database audit logs
- Found the exception was a NullPointerException in a tax calculation path

**Fixed logging:**
```java
try {
    orderService.process(order);
} catch (Exception e) {
    log.error("Order processing failed",
        "orderId", order.getId(),
        "customerId", order.getCustomerId(),
        "stage", "tax_calculation",
        "error", e.getMessage(),
        e);   // stack trace included
    throw new OrderProcessingException("Failed to process order " + order.getId(), e);
}
```

**New log (actionable in 2 minutes):**
```json
{
  "level": "ERROR",
  "message": "Order processing failed",
  "orderId": "ORD-8472",
  "customerId": "CUST-1291",
  "stage": "tax_calculation",
  "error": "NullPointerException: taxService.calculate() returned null",
  "stackTrace": "com.example.OrderService.process(OrderService.java:87)..."
}
```

---

## Incident 2: I/O Bottleneck From Excessive DEBUG Logging

**Service:** Inventory sync. **Symptom:** Service degraded to 10% throughput after new deployment.

**Root cause:**
```java
// New code: someone left DEBUG in with heavy payload logging
for (Product product : allProducts) {   // 100,000 products every 5 minutes
    log.debug("Sync product: {}", product);  // serializes full Product object
    inventoryService.sync(product);
}
```

`product.toString()` serialized a 512-byte JSON per product. At 100K products × 512 bytes = 50MB of logs per sync cycle. Logback was synchronous; I/O writes were stalling sync threads.

**Fix 1: Guard debug log with level check**

```java
if (log.isDebugEnabled()) {
    log.debug("Sync product: {}", product.getId());  // only PK, not full object
}
```

**Fix 2: Async appender**

```xml
<appender name="ASYNC_FILE" class="ch.qos.logback.classic.AsyncAppender">
    <discardingThreshold>0</discardingThreshold>
    <queueSize>512</queueSize>
    <appender-ref ref="JSON_FILE"/>
</appender>
```

Async appender decouples log writes from the calling thread. Application thread hands message to a queue; a background thread writes to disk. Prevents I/O from blocking business logic.

---

## Production Logging Pattern: Full Controller Example

```java
@RestController
@RequestMapping("/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestBody @Valid OrderRequest req,
            HttpServletRequest httpReq) {

        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);
        long start = System.nanoTime();

        try {
            log.info("Order creation started",
                "customerId", req.getCustomerId(),
                "itemCount", req.getItems().size());

            Order order = orderService.create(req);
            long elapsed = (System.nanoTime() - start) / 1_000_000;

            log.info("Order created",
                "orderId", order.getId(),
                "totalAmount", order.getTotal(),
                "durationMs", elapsed);

            return ResponseEntity.status(201).body(order);

        } catch (InvalidOrderException e) {
            log.warn("Order rejected",
                "customerId", req.getCustomerId(),
                "reason", e.getMessage());
            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (Exception e) {
            log.error("Unexpected error creating order",
                "customerId", req.getCustomerId(),
                e);
            return ResponseEntity.status(500).body("Internal error. RequestId: " + requestId);

        } finally {
            MDC.clear();  // critical: thread pool reuse
        }
    }
}
```

Key elements:
- `requestId` in MDC → links all logs for this one request across threads and services
- Log at entry (context) + success (outcome + timing) + each failure path
- Always `MDC.clear()` in `finally`
- Return `requestId` in error response → customer can report it; you can find it in logs

---

## Distributed Tracing With MDC Across Services

```
HTTP Request → ServiceA → ServiceB → ServiceC
                              ↓
              Each service must propagate requestId in headers
```

**ServiceA (entry point):**
```java
String traceId = request.getHeader("X-Trace-Id");
if (traceId == null) traceId = UUID.randomUUID().toString();
MDC.put("traceId", traceId);

// Pass to downstream calls
httpClient.header("X-Trace-Id", traceId);
```

**ServiceB (downstream):**
```java
String traceId = incomingRequest.getHeader("X-Trace-Id");
MDC.put("traceId", traceId);
// All logs now include this traceId automatically
```

In your log aggregation system (Kibana, Datadog), search `traceId:"abc-123"` and see the complete trace across all services.

This is a manual implementation of what OpenTelemetry provides automatically. In modern services, use `spring-boot-starter-actuator` with Micrometer Tracing or the OpenTelemetry Java agent.

---

## Security: Never Log These

| Category | Example | Risk |
|----------|---------|------|
| Passwords | `user123pass` | Credential compromise |
| API keys / tokens | `sk_live_abc123` | Account takeover |
| Credit card numbers | `4111 1111 1111 1111` | PCI DSS violation |
| SSN / Government IDs | `123-45-6789` | Identity theft |
| Session tokens | `eyJhbGc...` | Session hijacking |
| OAuth codes | `4/P7q...` | Auth bypass |

**Log instead:** reference IDs, operation names, user IDs (not credentials), last 4 digits of card (never full number).

---

## Alerting Patterns: What to Monitor

```yaml
# Datadog / Prometheus alerting rules

# Too many errors in 5 minutes
alert:
  expr: rate(log_level{level="ERROR"}[5m]) > 10
  severity: high

# Order failures
alert:
  expr: rate(app_orders_failed_total[5m]) > 5
  severity: critical

# Slow operations: p99 latency alert
alert:
  expr: histogram_quantile(0.99, app_request_duration_ms) > 500
  severity: warning
```

Log-level alerts are a last resort — better to instrument metrics and alert on metrics. But having error rate alerting based on log volume catches un-instrumented failure paths.

---

## Learn More
- [OpenTelemetry Java — opentelemetry.io](https://opentelemetry.io/docs/instrumentation/java/)
- [MDC with Spring — Baeldung](https://www.baeldung.com/mdc-in-log4j2-logback)
- [Async Appender — Logback Docs](https://logback.qos.ch/manual/appenders.html#AsyncAppender)
- [Logframe Security Best Practices — OWASP Logging Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html)
- [Structured Logging with JSON — Baeldung](https://www.baeldung.com/java-structured-logging)
