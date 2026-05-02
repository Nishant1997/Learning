# Microservices — Service Decomposition, DDD, and Strangler Fig

---

## 1. What It Is and the Problem It Solves

A **monolith** deploys all functionality in one process. This is fine at small scale but becomes a bottleneck:
- A bug in the notification service causes the entire payment system to go down
- Deploying a 10-line fix requires redeploying the entire application
- One team's slow build delays every other team's release
- You can only scale all parts together, even if only the search service needs 10x load

**Microservices** decompose a system into independently deployable services, each owning its data and business capability.

```
Monolith:
  ┌─────────────────────────────────────────────────────┐
  │  Orders │ Payments │ Inventory │ Notifications │ ... │  ← 1 process
  └─────────────────────────────────────────────────────┘

Microservices:
  ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐
  │  Order   │   │ Payment  │   │Inventory │   │Notifica- │  ← Separate processes,
  │ Service  │   │ Service  │   │ Service  │   │  tions   │    separate DBs,
  └──────────┘   └──────────┘   └──────────┘   └──────────┘    separate deploys
```

---

## 2. How It Works

### Domain-Driven Design (DDD) — The Decomposition Guide

The hardest question in microservices: **where do you draw the service boundaries?**

DDD provides a framework: identify **Bounded Contexts** — cohesive areas of the domain with their own ubiquitous language and data model.

```
E-commerce Domain:
  ┌─────────────────────┐     ┌─────────────────────┐
  │  Order Context       │     │  Catalog Context     │
  │  Order, OrderItem    │     │  Product, Category   │
  │  "Order" owned here  │     │  "Product" owned here│
  └─────────────────────┘     └─────────────────────┘
  ┌─────────────────────┐     ┌─────────────────────┐
  │  Payment Context     │     │  Shipping Context    │
  │  Payment, Invoice    │     │  Shipment, Route     │
  │  "Amount" means $$$  │     │  "Address" = dest    │
  └─────────────────────┘     └─────────────────────┘

  "Product" in Order Context = { productId, name, price } (snapshot at order time)
  "Product" in Catalog Context = { id, name, price, description, images, inventory, SEO... }
  Same word, different meaning in different contexts — that's a boundary!
```

**Decomposition heuristics:**
1. **By business capability**: Order Management, Payment Processing, Inventory, Customer Profile — functional areas of the business.
2. **By subdomain**: Core domain (your competitive advantage), supporting domains, generic domains (authentication = generic — use a third-party).
3. **By volatility**: group things that change together; separate things that change independently.
4. **By team**: Conway's Law — "Systems mirror the communication structures of the organizations that build them." Build the org structure you want, systems will follow.

### What Each Service Owns

```
Order Service:
  ✅ Orders DB (owns schema: orders, order_items)
  ✅ Order business logic
  ✅ Order API (/v1/orders)
  ❌ Does NOT access Payment Service's DB directly
  ❌ Does NOT share the Order Model class with Payment Service (separate schemas)

Payment Service:
  ✅ Payments DB (payments, transactions, refunds)
  ✅ Payment API (/v1/payments)
  ✅ Integration with Stripe/PayPal
  ❌ Does NOT share tables with Order Service

Communication between them:
  Synchronous: REST/gRPC API calls
  Asynchronous: events (OrderCreated → Payment Service processes payment)
```

### Service Granularity — How Small Is Too Small?

```
Too coarse (God Service):
  User Service — handles auth, profile, preferences, billing address,
                 loyalty points, notifications, email, shipping address...
  → basically a mini-monolith; one team bottleneck; deploy all or nothing

Too fine (Nano Service):
  OrderItemService, OrderStatusService, OrderShippingAddressService...
  → 1 business operation = 10 HTTP calls, network overhead, versioning nightmare,
    distributed transactions everywhere

Sweet Spot — Single Responsibility at the Capability Level:
  Order Service — place orders, view orders, cancel orders
  Customer Service — profile, preferences, addresses
  (Not "address service" and "preference service" separately)

Rule of thumb:
  Can one pizza team (6–8 people) own and operate it independently?
  Does it have one clear business capability?
  Can you deploy it without changing other services?
```

### Strangler Fig Pattern — Migrating from Monolith

Named after the strangler fig tree that grows around a host tree and eventually replaces it. Migrate a monolith incrementally without a big-bang rewrite.

```
Phase 1: Add a facade/router in front of the monolith
  Client → [API Gateway / Facade] → [Monolith]
                                    ^ Routes all traffic to monolith

Phase 2: Extract Service 1 (Authentication)
  Client → [Facade] → [Auth Service]  ← New microservice handles /auth/*
                   → [Monolith]       ← Everything else still in monolith

Phase 3: Extract Service 2 (Orders)
  Client → [Facade] → [Auth Service]
                   → [Order Service]  ← New
                   → [Monolith]       ← Remaining

Phase N: Monolith is strangled — facade routes everything to microservices
  Client → [Facade] → [Auth Service]
                   → [Order Service]
                   → [Payment Service]
                   → [Inventory Service]
  Monolith decommissioned
```

```java
// Spring Cloud Gateway as strangler facade
// Routes specific paths to new services; remaining → monolith
spring:
  cloud:
    gateway:
      routes:
        - id: auth-service
          uri: http://auth-service:8080
          predicates:
            - Path=/api/v1/auth/**
        - id: order-service
          uri: http://order-service:8080
          predicates:
            - Path=/api/v1/orders/**
        - id: monolith
          uri: http://monolith:8080
          predicates:
            - Path=/**   # Catch-all: remaining routes go to monolith
```

### Anti-Corruption Layer (ACL)

When two bounded contexts use incompatible models, an ACL translates between them:

```java
// Order Service needs Product data from Catalog Service
// Catalog's "Product" struct is complex; Order only needs a snapshot
@Component
public class ProductCatalogACL {
    private final CatalogServiceClient catalogClient;

    public OrderProduct getProductForOrder(UUID productId) {
        CatalogProduct catalogProduct = catalogClient.getProduct(productId);
        // Translate from Catalog's model to Order's model
        return new OrderProduct(
            catalogProduct.getId(),
            catalogProduct.getDisplayName(),       // Catalog uses displayName
            catalogProduct.getPriceTiers().get(0).getBasePrice()  // Order just needs price
        );
    }
}
```

---

## 3. Available as a Service

| Need | Services |
|------|----------|
| **Service deployment** | Kubernetes (most common), AWS ECS/EKS, Google Cloud Run |
| **API Gateway** | Kong, AWS API Gateway, Nginx, Spring Cloud Gateway |
| **Service discovery** | Consul, Eureka (Spring Cloud), Kubernetes DNS built-in |
| **Configuration** | Spring Cloud Config, HashiCorp Consul, AWS Parameter Store |
| **Distributed tracing** | Jaeger, Zipkin, AWS X-Ray, Datadog APM, OpenTelemetry |
| **Migrations/decomposition** | Strangler Fig (pattern, not a service); Envoy (proxy for ACL) |

---

## 4. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Distributed monolith** | Microservices but all share a single database → no independent deploy | Enforce database-per-service rule; use events for cross-service data sharing |
| **Chatty service calls** | 20+ synchronous calls to render one UI page → latency compounds | BFF (Backend for Frontend) aggregates calls; GraphQL federation; async data loading |
| **Cascading failures** | Service A calls B calls C; C goes down → B's threads exhaust → A fails | Circuit breaker at every synchronous call boundary; bulkhead pattern; timeouts required |
| **Data consistency** | Order placed but inventory reservation failed → oversell | Saga pattern for distributed transactions; never assume cross-service consistency |
| **Service boundary mistakes** | Split prematurely: only 1 team, no real scale need → network overhead + complexity | Start with a modular monolith; extract services when you feel the monolith pain (team contention, scaling mismatch) |
| **Backward compatibility** | Service A deploys with new API; Service B still uses old → failures | Contract testing (Pact); semantic versioning; never break existing response fields; additive changes only |

---

## 5. Interview Tradeoff Q&A

**Q: How do you decide where to draw service boundaries?**
> Use DDD bounded contexts as the guide: identify where the domain language changes or becomes ambiguous. Ask: (1) Does this area of the domain have a distinct business capability? (2) Can one team own it end-to-end? (3) Does it change at a different rate than neighboring functionality? (4) Does it need to scale independently? Avoid splitting by technical layer (don't make a "repository service" or "utility service"). Also consider: don't decompose too early. A modular monolith — well-structured code with clear module boundaries, all in one deployable — is often the right first step. Extract services once you feel real pain: team coordination overhead, deployment bottlenecks, or scaling mismatches.

**Q: What is Conway's Law and how does it affect microservices design?**
> Conway's Law: "Any organization that designs a system will produce a design whose structure is a copy of the organization's communication structure." If you have one big team, you build a monolith. If you want microservices, you need to organize into small, autonomous teams — each owning one or a few services end-to-end (code, database, deployment, on-call). The "Inverse Conway's Maneuver": intentionally structure teams around the system architecture you want and let the code naturally follow. A common failure pattern: a team tries to adopt microservices but keeps having centralized database, design review, or deployment approval processes — the org structure fights the architecture.

**Q: How do you handle a business transaction that spans multiple services?**
> Two options: (1) **Saga pattern** — break the transaction into local transactions per service. Each service commits locally and emits an event (choreography) or receives a command (orchestration). If a step fails, compensating transactions roll back previous steps. This is eventual consistency, not ACID. (2) **Rethink the boundary** — if two "services" need a distributed transaction for every business operation, they might be one service (cohesion violation). Sometimes the answer is "merge these into one service." Avoid two-phase commit (2PC) — it's fragile, blocks resources, and rarely scales. Design for eventual consistency, and build idempotent compensating transactions.

**Q: What is the difference between the Strangler Fig pattern and a Big Bang rewrite?**
> **Big Bang rewrite**: stop the world, rewrite everything, cut over. Historical failure rate is very high — new system never reaches feature parity; business can't pause; regressions appear at launch. **Strangler Fig**: place a routing facade in front of the monolith; incrementally migrate one capability at a time to new services; each migration is a small, testable change; monolith shrinks gradually. Key advantages: the business keeps running throughout, each extracted service is validated in production before the next, you can stop at any point with a still-working system. Requires discipline to keep the facade routing clean and avoid splitting a feature partially.

---

## 6. When NOT to Use Microservices

- **Small teams (<10 engineers)**: microservices multiply operational complexity — service discovery, distributed tracing, multi-service deployments, network latency debugging — overhead that small teams cannot justify. A modular monolith deploys in minutes, debugs in seconds.
- **Early-stage startups**: your domain model is not yet stable; you don't know where the right boundaries are. Premature decomposition creates the wrong services that are painful to merge. Start monolith, extract later.
- **Strong transactional consistency required**: if every user operation must update multiple domains atomically (strong ACID), microservices fight this at every step. Consider whether the domain model is wrong, or whether a monolith is the right choice.
- **When you don't have DevOps maturity**: microservices require CI/CD pipelines per service, container orchestration (K8s), distributed tracing, service health monitoring. Without these, microservices are harder to operate than the monolith they replaced.
