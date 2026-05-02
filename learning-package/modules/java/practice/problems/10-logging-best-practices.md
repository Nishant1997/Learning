# Problems: Logging Best Practices

## Problem 1 (Easy): Spot Missing Context

**Type:** Fundamentals

**Problem Statement:**
Your error log shows:

```
[2024-01-15 14:23:45] ERROR: Payment failed
[2024-01-15 14:23:46] ERROR: Retry succeeded
```

This is insufficient. What's missing?

1. User ID (which customer?)
2. Amount (how much money?)
3. Payment method
4. Reason for failure (network, validation, rate limit?)
5. Request tracing ID

**Improved log:**
```
[2024-01-15 14:23:45] ERROR: Payment failed 
  userId=user_123 orderId=order_456 amount=99.99 
  paymentMethod=credit_card error=DECLINED reason="Card expired"
  requestId=req_789abcdef
```

Write: What structured fields should be in a payment domain log?

---

## Problem 2 (Medium): Detect PII Leakage

**Type:** Security Issue

**Problem Statement:**
Your logs contain sensitive data:

```
[2024-01-15] INFO: User login attempt
  email="alice@company.com" 
  password="MySecure123!" 
  ipAddress="203.0.113.42"
  ssn="123-45-6789"
```

Questions:
1. Which fields are PII?
2. How to redact safely?
3. How to audit logs for violations?

**Redacted version:**
```
[2024-01-15] INFO: User login attempt
  userId=user_123
  email=***redacted***
  ipAddress=203.0.*.* 
  # don't log passwords or SSNs at all
```

Design a redaction policy for your service.

---

## Problem 3 (Medium): Design Structured Logging Schema

**Type:** Production Architecture

**Problem Statement:**
Your team uses unstructured logs (free text), making analysis hard:

```
[2024-01-15] Processed 523 transactions in 2.3 seconds, 15 failures
[2024-01-15] Database ping: 45ms
[2024-01-15] Cache miss ratio: 12%
```

Convert to structured logging (JSON):

```json
{
  "timestamp": "2024-01-15T14:23:45.123Z",
  "level": "INFO",
  "service": "transaction-processor",
  "event": "batch_processed",
  "metrics": {
    "total": 523,
    "failed": 15,
    "durationMs": 2300
  },
  "requestId": "req_789abc"
}
```

Questions:
1. Define schema for your domain
2. How to query logs (ELK stack)?
3. Cardinality concerns?

---

## Problem 4 (Medium): Implement Request Tracing

**Type:** Production Feature

**Problem Statement:**
Your service has 5 layers:
1. API Gateway (receives request)
2. User Service
3. Auth Service
4. Payment Service
5. Database

A customer reports slow payment. You need to trace the request path.

**Solution:**
```java
// Generate requestId at entry point
String requestId = UUID.randomUUID().toString();
MDC.put("requestId", requestId);  // Log context

// Propagate through HTTP headers
HttpHeaders headers = new HttpHeaders();
headers.add("X-Request-ID", requestId);

// Log at each layer
logger.info("User lookup", 
  "userId", userId, 
  "requestId", MDC.get("requestId"),
  "duration", 45);
```

Design:
1. How to pass requestId through service calls?
2. Log aggregation to group by requestId
3. Visualize timeline

---

## Problem 5 (Hard): Debug Cardinality Explosion

**Type:** Production Incident

**Problem Statement:**
Your Elasticsearch cluster is slow. Logs show:

```
High cardinality field detected: "user_id"
Unique values: 50 million!
```

This inflates index size and query latency.

**Example:**
```json
{
  "timestamp": "2024-01-15T14:23:45Z",
  "user_id": "user_12345",  // ← 50 million unique values!
  "action": "login"
}
```

Why is this bad?
1. Each unique user_id creates new Elasticsearch shard entry
2. 50M entries × size = massive index
3. Queries slow down (searching 50M values)

**Solution:**
```json
{
  "timestamp": "2024-01-15T14:23:45Z",
  "user_segment": "premium",  // ← Only 5 values
  "action": "login"
  // Don't log individual user_id, just segment/cohort
}
```

Questions:
1. Identify high-cardinality fields in this log
2. What's an acceptable cardinality level (< 100 values)?
3. Audit process to prevent explosion

---

## Problem 6 (Hard): Query Latency from Log Timestamps

**Type:** Performance Debugging

**Problem Statement:**
Customer says: "Page load takes forever."

Your distributed logs show:

```
[14:23:45.001] api-gateway: Request received
  requestId=req_abc duration=undefined

[14:23:45.005] auth-service: User validation
  requestId=req_abc duration=4ms

[14:23:45.023] user-service: Profile lookup
  requestId=req_abc duration=18ms

[14:23:46.045] payment-service: Check balance
  requestId=req_abc duration=1022ms ← SLOW!

[14:23:46.055] api-gateway: Response sent
  requestId=req_abc totalDuration=1054ms
```

Questions:
1. Where is the bottleneck? (payment service: 1022ms)
2. Is it payment-service slow or its downstream dep?
3. Design query to find all slow requests (> 500ms)

**Query (ELK/Datadog):**
```
requestId=req_abc 
| stats min(timestamp) as start, max(timestamp) as end by service
| eval duration = (end - start) * 1000
| where duration > 500
```

---

## Solutions Checklist

- [ ] PII identified and redacted
- [ ] Structured schema designed
- [ ] Tracing across services verified
- [ ] Cardinality monitored
- [ ] Performance issues correlated to logs
- [ ] Alerts configured for anomalies
