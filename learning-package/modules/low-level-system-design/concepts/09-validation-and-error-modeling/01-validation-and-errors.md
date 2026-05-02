# Validation and Error Modeling

## 1. What It Is and Why It Matters

Strong LLD defines both happy-path behavior and explicit failure semantics.
Validation prevents bad state entry; error models keep behavior predictable.

## 2. How It Works

Validation layers:
- Input/schema validation at boundary.
- Domain invariant validation in model.
- Policy validation in use-case/service layer.

Error taxonomy:
- Business errors (expected): insufficient balance, invalid state transition.
- Technical errors (unexpected): timeout, DB unavailable.

## 3. Common Approaches

- Result types for business outcomes.
- Exceptions for technical failures.
- Error codes mapped to API responses.

## 4. Build From Scratch (Java Sketch)

```java
public sealed interface TransferResult permits TransferSuccess, TransferRejected {}
public record TransferSuccess(String transactionId) implements TransferResult {}
public record TransferRejected(String reason) implements TransferResult {}

public TransferResult transfer(Account from, Account to, Money amount) {
    if (amount.isNegativeOrZero()) return new TransferRejected("INVALID_AMOUNT");
    if (!from.canDebit(amount)) return new TransferRejected("INSUFFICIENT_FUNDS");
    from.debit(amount);
    to.credit(amount);
    return new TransferSuccess(UUID.randomUUID().toString());
}
```

## 5. Edge Cases and Failure Modes

- Silent failures via null returns.
- Mixed exception/result patterns causing confusion.
- Domain validations implemented only in controllers.

## 6. Interview Tradeoff Q and A

Q: When to use exceptions?
A: Use exceptions for unexpected technical failures; model expected business outcomes explicitly.

## 7. When Not To Use

- Avoid over-engineered error hierarchies for tiny modules.
