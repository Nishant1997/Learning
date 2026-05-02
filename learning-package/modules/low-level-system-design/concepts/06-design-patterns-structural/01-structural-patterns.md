# Structural Patterns

## 1. What It Is and Why It Matters

Structural patterns organize class/object composition for better adaptability and integration.

Core patterns:
- Adapter
- Decorator
- Facade
- Composite
- Proxy

## 2. How It Works

Typical situations:
- Adapter wraps third-party API mismatch.
- Decorator adds behavior without subclass explosion.
- Facade simplifies subsystem usage.

## 3. Common Approaches

- Use decorators for cross-cutting features like caching, retries, metrics.
- Use adapters at integration boundaries only.
- Use proxies for lazy loading and access control.

## 4. Build From Scratch (Java Sketch)

```java
public interface Notifier {
    void send(String message);
}

public final class EmailNotifier implements Notifier {
    public void send(String message) { }
}

public final class MetricsNotifierDecorator implements Notifier {
    private final Notifier delegate;
    public MetricsNotifierDecorator(Notifier delegate) { this.delegate = delegate; }

    public void send(String message) {
        long start = System.nanoTime();
        delegate.send(message);
        long elapsed = System.nanoTime() - start;
        // record metric
    }
}
```

## 5. Edge Cases and Failure Modes

- Deep decorator chains making debugging difficult.
- Facade becoming a god object.
- Adapter leaking source-system semantics to domain layer.

## 6. Interview Tradeoff Q and A

Q: Decorator vs inheritance?
A: Decorator composes behavior dynamically; inheritance is static and can explode combinations.

## 7. When Not To Use

- Avoid façade if consumers still need all subsystem details anyway.
