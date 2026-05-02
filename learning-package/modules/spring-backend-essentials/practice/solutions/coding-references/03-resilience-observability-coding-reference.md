# Resilience and Observability Coding Reference

## Resilience4j with Fallback
```java
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.springframework.stereotype.Service;

@Service
class PaymentGatewayService {

    @Retry(name = "payment")
    @CircuitBreaker(name = "payment", fallbackMethod = "fallback")
    @TimeLimiter(name = "payment")
    public java.util.concurrent.CompletableFuture<PaymentResult> charge(PaymentCommand command) {
        return java.util.concurrent.CompletableFuture.supplyAsync(() -> new PaymentResult("APPROVED"));
    }

    public java.util.concurrent.CompletableFuture<PaymentResult> fallback(PaymentCommand command, Throwable t) {
        return java.util.concurrent.CompletableFuture.completedFuture(new PaymentResult("PENDING_REVIEW"));
    }
}

record PaymentCommand(String orderId, java.math.BigDecimal amount) {}
record PaymentResult(String status) {}
```

## Micrometer Metrics
```java
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
class OrderMetrics {
    private final Counter created;
    private final Timer latency;

    OrderMetrics(MeterRegistry registry) {
        this.created = registry.counter("orders.created.total");
        this.latency = registry.timer("orders.create.latency");
    }

    void onCreated() { created.increment(); }
    <T> T record(java.util.concurrent.Callable<T> callable) throws Exception { return latency.recordCallable(callable); }
}
```

## OpenTelemetry Span Example
```java
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.stereotype.Component;

@Component
class TraceHelper {
    private final Tracer tracer;

    TraceHelper(Tracer tracer) { this.tracer = tracer; }

    <T> T traced(String name, java.util.concurrent.Callable<T> block) throws Exception {
        Span span = tracer.spanBuilder(name).startSpan();
        try (var ignored = span.makeCurrent()) {
            return block.call();
        } finally {
            span.end();
        }
    }
}
```
