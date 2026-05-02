# Competitive & Interview Problems: OOP and API Design

## Problem 1 (Medium): System Design - Design a URL Shortener

**Pattern:** Distributed System Design

Design a URL shortening service like bit.ly:
- Encode long URL to short code
- Decode short code back to long URL
- Handle 1M URLs/day, 100M requests/day

**Requirements:**
- Short URL: base62 encoding of counter
- TTL: URLs expire after 2 years
- Analytics: track clicks per URL

**Questions:**
1. How to generate unique short codes?
2. Database schema?
3. Cache strategy?
4. Handle collisions?

---

## Problem 2 (Hard): Abstraction - Design Payment Gateway

**Pattern:** Clean Architecture

Design extensible payment gateway supporting multiple providers (Stripe, PayPal, Square).

```
PaymentProcessor
├── StripeAdapter
├── PayPalAdapter  
└── SquareAdapter
```

Requirements:
- Unified API for all providers
- Easy to add new provider without changing existing code
- Retry logic, error handling
- Mock provider for testing

**Questions:**
1. Use Strategy or Adapter pattern?
2. How to handle provider-specific error codes?

---

## Problem 3 (Medium): Inheritance - Designing Shape Hierarchy

**Pattern:** Object hierarchy

Design class hierarchy for geometric shapes:
- Shape (base)
  - Circle
  - Rectangle
  - Triangle

Methods: `area()`, `perimeter()`, `scale(factor)`

**Questions:**
1. When to use abstract class vs interface?
2. How to prevent invalid inheritance (e.g., mutable 3D shape)?

---

## Problem 4 (Hard): API Versioning Gotcha

**Pattern:** API Evolution

Your API changed:
- v1: `GET /users/{id}` returns `{name, email}`
- v2: `GET /users/{id}` returns `{id, name, email, role}`

**Questions:**
1. How to support both versions?
2. How to migrate clients?
3. Deprecation strategy?

---

## Problem 5 (Medium): Composition vs Inheritance

**Pattern:** Design tradeoff

```
// Bad: inheritance
class Robot extends Machine {
    void walk() { }
    void fly() { }  // Not all robots fly!
}

// Good: composition
class Robot {
    Locomotor locomotor;  // Can be walker, flyer, crawler
}
```

**Interview**: When to use composition over inheritance?

---

## Problem 6 (Hard): Design Resilient Microservice Client

**Pattern:** Fault tolerance

Design HTTP client that:
- Retries failed requests (with backoff)
- Times out slow requests
- Circuit breaker for downed services
- Metrics/monitoring

**Requirements:**
- Max retries: 3
- Timeout: 5 seconds
- Backoff: exponential
- Open circuit after: 5 consecutive failures

---

## Solutions Checklist

- [ ] Requirements clarified
- [ ] Scalability considered
- [ ] Error handling designed
- [ ] Extensibility planned
- [ ] Trade-offs discussed
