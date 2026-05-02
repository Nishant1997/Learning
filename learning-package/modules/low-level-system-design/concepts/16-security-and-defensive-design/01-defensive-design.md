# Security and Defensive Design

## 1. What It Is and Why It Matters

Low-level design must prevent misuse and unsafe states, not only implement features.
Defensive design limits blast radius of bad inputs and unexpected behavior.

## 2. How It Works

Principles:
- Validate all external input.
- Use immutable value objects for critical data.
- Enforce authorization close to business operations.
- Keep secrets out of object graphs and logs.

## 3. Common Approaches

- Value-object validation in constructors.
- Policy guards before mutating operations.
- Safe defaults and explicit deny behavior.

## 4. Build From Scratch (Java Sketch)

```java
public final class EmailAddress {
    private final String value;

    public EmailAddress(String value) {
        if (value == null || !value.matches("^[^@]+@[^@]+\\.[^@]+$")) {
            throw new IllegalArgumentException("Invalid email");
        }
        this.value = value;
    }
}

public final class AccessPolicy {
    public void ensureCanCancelOrder(User user, Order order) {
        if (!user.id().equals(order.ownerId()) && !user.hasRole("ADMIN")) {
            throw new SecurityException("Forbidden");
        }
    }
}
```

## 5. Edge Cases and Failure Modes

- Trusting IDs from client without ownership verification.
- Logging tokens or personal data in debug messages.
- Fail-open authorization behavior.

## 6. Interview Tradeoff Q and A

Q: Where should auth checks live?
A: At API edge and again at use-case/domain boundary for defense in depth.

## 7. When Not To Use

- Do not overbuild cryptography primitives yourself; use vetted libraries and platform services.
