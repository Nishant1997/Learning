# Logging Practice Problems

## Problem 1: Design a Logging Strategy

**Statement:**
You're building a payment processing service. Design a logging strategy for the following scenarios:

1. User initiates a payment for an order.
2. Payment request is sent to external gateway.
3. Gateway responds with success or failure.
4. Order status is updated.
5. Customer receives a confirmation email.

For each step, decide:
- What log level (ERROR, WARN, INFO, DEBUG)?
- What context should be included?
- What should NOT be logged (security/privacy)?

**Interview Focus:**
1. Justify level choices.
2. Show how you'd correlate logs across distributed calls.
3. Explain how you'd make logs searchable in production.

**Solution Outline:**
```
1. User initiates payment
   Level: INFO
   Context: orderId, customerId, amount, timestamp
   NOT: full payment object with card details
   
2. Gateway request sent
   Level: DEBUG (more verbose)
   Context: orderId, gatewayRequestId, retryAttempt
   NOT: request body containing sensitive data

3. Gateway response
   Level: INFO (if success) or WARN (if retryable error) or ERROR (if unrecoverable)
   Context: gatewayRequestId, responseCode, message
   NOT: full response body

4. Order status updated
   Level: INFO
   Context: orderId, oldStatus, newStatus, updatedBy
   NOT: financial details

5. Email sent
   Level: INFO
   Context: customerId, emailAddress (sanitized), templateId
   NOT: customer email body (privacy)
```

Add request ID to all logs for tracing:
```java
String requestId = UUID.randomUUID().toString();
log.info("Payment initiated", "requestId", requestId, "orderId", orderId, "amount", amount);
// Logs are searchable by requestId across service boundaries
```

---

## Problem 2: Spot Security Issues in Logging

**Statement:**
Find all security and performance issues in the code below:

```java
@RestController
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        log.debug("Login attempt with username: {}", req.getUsername());
        log.debug("Password provided: {}", req.getPassword());
        
        User user = userRepository.findByUsername(req.getUsername());
        log.debug("User found: {}", user);
        
        if (user != null && user.getPassword().equals(req.getPassword())) {
            for (String permission : user.getPermissions()) {
                log.debug("User has permission: {}", permission);
            }
            log.info("Login successful for user {}", user.getEmail());
            return ResponseEntity.ok(new LoginResponse(user.getId()));
        } else {
            log.warn("Login failed for username: {}", req.getUsername());
        }
    }
}
```

**Interview Focus:**
1. Identify all security violations.
2. Identify performance issues.
3. Propose fixes.

**Solution Outline:**
**Security issues:**
- Line 2: Don't log password!
- Line 5: Don't log entire user object (may contain sensitive fields)
- Line 11: Logging user email potentially leaks information to attackers monitoring logs

**Performance issue:**
- Lines 7-9: Logging every permission in a loop can spam logs for users with many permissions

**Fixed:**
```java
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest req) {
    String username = req.getUsername();
    
    User user = userRepository.findByUsername(username);
    
    if (user != null && user.getPassword().equals(req.getPassword())) {
        log.info("User authentication successful", 
                 "userId", user.getId(), 
                 "permissionCount", user.getPermissions().size());
        return ResponseEntity.ok(new LoginResponse(user.getId()));
    } else {
        log.warn("Authentication failed", "username", username);
    }
}
```

---

## Problem 3: Implement Application Tracing

**Statement:**
Design a tracing mechanism so that all logs for a single user request are correlated, even when the request is forwarded to multiple services.

Example flow:
1. Client calls Service A with request.
2. Service A calls Service B.
3. Service B calls Service C.
4. Log from Service C should be findable from Service A's request ID.

**Interview Focus:**
1. How do you propagate request ID across services?
2. What's the MDC (Mapped Diagnostic Context) pattern?
3. How would you implement this with SLF4J?

**Solution Outline:**
```java
// Service A: entry point
@RestController
public class OrderController {
    @PostMapping("/orders")
    public ResponseEntity<?> createOrder(@RequestBody Order req) {
        String requestId = UUID.randomUUID().toString();
        
        // Store in thread-local for SLF4J MDC
        MDC.put("requestId", requestId);
        
        try {
            log.info("Order creation started");
            OrderResponse res = orderService.create(req);
            
            // Call Service B, pass requestId in header
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Request-ID", requestId);
            restTemplate.postForObject("http://payment-service/process", 
                                      req, 
                                      OrderResponse.class);
            
            log.info("Order creation completed");
            return ResponseEntity.ok(res);
        } finally {
            MDC.remove("requestId");  // cleanup
        }
    }
}

// Service B: receipt
@RestController
public class PaymentController {
    @PostMapping("/process")
    public ResponseEntity<?> process(@RequestBody Payment req,
                                      @RequestHeader("X-Request-ID") String requestId) {
        MDC.put("requestId", requestId);  // restore context
        
        try {
            log.info("Payment processing started");
            // ...
            return ResponseEntity.ok(result);
        } finally {
            MDC.remove("requestId");
        }
    }
}

// logback.xml configuration
<configuration>
  <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
    <encoder>
      <pattern>%d [requestId=%X{requestId}] %-5level %logger - %msg%n</pattern>
    </encoder>
  </appender>
</configuration>

// Result: all logs for a request can be grepped by requestId
// $ grep "requestId=abc-123" logs/*.log
```
