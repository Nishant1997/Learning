# Exception Handling and Resilience — Interview Questions

---

## Level 1: Junior (0–2 years)

**Q1. What is the difference between checked and unchecked exceptions?**
> Checked: must be caught or declared with `throws`. Represent expected failures at I/O or external boundaries. Unchecked (RuntimeException): don't need to be declared. Represent bugs or unrecoverable conditions.

**Q2. What is try-with-resources and why is it important?**
> A `try` block that automatically closes any `AutoCloseable` resources when the block exits — normal or exceptional. Important because without it, a thrown exception in the block skips the `close()` call, leaking connections, file handles, or sockets.

**Q3. Why should you not catch `Exception` broadly?**
> You'd accidentally catch `RuntimeException` subtypes (NPE, illegal state) that indicate programming bugs and should propagate to be fixed. Over-broad catching hides real bugs.

**Q4. What does exception chaining mean?**
> Passing the original exception as a `cause` when creating a new one: `throw new DomainException("msg", originalException)`. It preserves the full stack trace, enabling debugging without losing context.

**Q5. What happens if you throw an exception inside a `finally` block?**
> The original exception being propagated is suppressed and lost. The new exception from `finally` replaces it. This is a common bug. Try-with-resources handles this correctly — exceptions from `close()` are added as suppressed exceptions, not replacing the original.

---

## Level 2: Mid-Level (2–5 years)

**Q1. When should you convert checked exceptions to unchecked? Give an example.**
> When callers cannot meaningfully recover from the exception, forcing them to handle it only adds noise. E.g., wrapping `SQLException` (checked) into a `DataAccessException` (unchecked) at the repository layer. Callers deal with domain semantics, not JDBC.

**Q2. You see this code: `catch (Exception e) { throw new RuntimeException(e); }`. What's right and wrong about it?**
> Right: it chains the original exception, preserving cause. Wrong: catching `Exception` is too broad — it wraps programming errors (NPE, etc.) unnecessarily, obscuring bugs. Better: catch only the specific exception types you expect.

**Q3. How does resource leak in JDBC lead to connection pool exhaustion?**
> If `Connection.close()` is not called (because code returned early or an exception was thrown before `close()`), that connection is held. Pool has a limit (e.g., 50 connections). Once all 50 are held but not returned, new requests time out waiting. Fix: always use try-with-resources.

**Q4. What context should you include when re-throwing an exception?**
> Business identifiers (userId, orderId, requestId), the operation name, relevant parameters (sanitized — no PII or secrets), and the original exception as cause.

---

## Level 3: Senior (5–8 years)

**Q1. Design exception hierarchy for a payment service. Which exceptions would you make checked vs unchecked?**
> Domain exceptions are unchecked (callers decide whether to handle, not forced):
> - `PaymentDeclinedException` — bank declined
> - `InvalidCardException` — wrong card number format
> - `OrderNotFoundException` — order doesn't exist
>
> Infrastructure exceptions wrapped internally, never exposed to callers:
> - `PaymentGatewayException` (wraps HTTP/network errors)
> - `DatabaseException` (wraps JDBC errors)
>
> No checked exceptions in public API — callers decide their own recovery.

**Q2. A microservice calls 3 downstream services. One fails. How do you design exception handling to ensure partial failures are handled gracefully?**
> Use the circuit breaker pattern on each downstream client. For optional data (enrichment), catch the exception and continue with defaults. For required data (payment), propagate as a domain exception and return error. Use a correlation ID so all logs across services are traceable. Use a retry with exponential backoff for transient failures only.

**Q3. How do you test exception handling logic?**
> Unit tests: mock dependencies to throw specific exceptions, assert that the service wraps them into expected domain exceptions. Integration tests: inject a fake dependency that fails on demand. Negative path testing is as important as happy path. Use `assertThrows()` in JUnit 5.

---

## Level 4: Staff / Principal (8+ years)

**Q1. Your team's microservices have inconsistent exception handling — some swallow, some log and re-throw, some only log. How do you fix this cross-cutting concern systematically?**
> Define an exception handling standard in a shared library: (1) A base `ServiceException` hierarchy all services use. (2) A global exception handler (Spring `@ControllerAdvice`) that maps domain exceptions to HTTP status codes consistently. (3) A middleware/aspect that logs all unhandled exceptions with correlation ID. (4) Static analysis rules (Sonar/PMD) that flag empty catch blocks and broad catches. Document the pattern, enforce via archunit tests for critical rules.

**Q2. Describe how exception handling in deeply nested call chains can destroy observability, and how to fix it structurally.**
> Each layer wraps the exception with its own type, potentially losing original context. After 5 layers, the exception message says "Order processing failed" with no traceable cause chain visible in dashboards (Datadog/Splunk treats each exception as independent). Fix: use a single wrapped exception at the outermost boundary, not at every layer — internal layers log context but re-throw the original. Use MDC to attach contextual IDs to all log lines in the thread, making log correlation possible without relying on exception message content.

---

## Level 5: Distinguished Engineer

**Q1. How do exception semantics in Java differ from structured error handling in modern languages (Rust `Result<T,E>`, Go `(T, error)`)? What would Java's exception model need to improve?**
> Java exceptions use out-of-band signaling (exceptions bypass normal control flow), making error handling opt-in (easy to forget `catch`). Rust `Result<T,E>` is in-band — callers must decide to handle or propagate (`?` operator) at call site; forgetting to handle is a compile error. Go's `(T, error)` return is in-band but informal. Java's checked exception system was an attempt at forced handling but it over-constrained callers. The pragmatic current trend in Java (Kotlin, Java records) is moving toward `Optional` and `sealed` result types for domain failures, and exceptions only for exceptional conditions — effectively converging toward `Result<T,E>` for expected failures.
