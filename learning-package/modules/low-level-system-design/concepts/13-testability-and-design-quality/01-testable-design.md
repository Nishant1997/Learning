# Testability and Design Quality

## 1. What It Is and Why It Matters

A design is only useful if it can be validated quickly and reliably.
Testable design lowers change risk and speeds delivery.

## 2. How It Works

Testability heuristics:
- Side effects at boundaries, pure logic at core.
- Constructor injection for dependencies.
- Deterministic behavior with clock/random abstractions.

## 3. Common Approaches

- Unit tests for domain and policy logic.
- Contract tests for interface implementations.
- Integration tests for repository and external adapters.

## 4. Build From Scratch (Java Sketch)

```java
public interface ClockProvider { Instant now(); }

public final class TokenService {
    private final ClockProvider clockProvider;

    public TokenService(ClockProvider clockProvider) {
        this.clockProvider = clockProvider;
    }

    public boolean isExpired(Instant expiry) {
        return clockProvider.now().isAfter(expiry);
    }
}
```

## 5. Edge Cases and Failure Modes

- Static utility dependencies preventing isolation.
- Time-based flaky tests due to real clock usage.
- Over-mocking internal details instead of behavior.

## 6. Interview Tradeoff Q and A

Q: What makes a class easy to unit test?
A: Small public surface, explicit dependencies, deterministic outputs, and minimal shared mutable state.

## 7. When Not To Use

- Avoid exhaustive unit tests for trivial pass-through code; prioritize behavior-rich logic.
