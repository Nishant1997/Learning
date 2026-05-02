# Inter-Service Communication — Sync, Async, Service Discovery, and BFF

---

## 1. What It Is and the Problem It Solves

In a distributed system, services must communicate. The method of communication profoundly affects availability, latency, consistency, and coupling.

```
Service A needs data from Service B.

Option 1 — Synchronous (HTTP/gRPC):
  A ──GET /products/123──→ B
  A blocks and waits...
  A ←── 200 { product }── B
  Tight coupling: if B is down, A fails. A's latency = A's work + B's latency.

Option 2 — Asynchronous (events/message queue):
  A publishes: "ProductViewed" event → Kafka
  B consumes event from Kafka when ready
  A does NOT wait. B can process whenever. No coupling of their uptimes.
```

The choice between sync and async is one of the most consequential design decisions in microservices.

---

## 2. Synchronous Communication

### REST Over HTTP

Good for: CRUD operations, request-response where the caller needs the result immediately to continue.

```java
// RestTemplate (legacy) or WebClient (reactive) or HttpInterface (Spring 6+)
@FeignClient(name = "product-service", url = "${product.service.url}")
public interface ProductServiceClient {
    @GetMapping("/v1/products/{id}")
    ProductResponse getProduct(@PathVariable UUID id);
}

// Usage with timeouts + circuit breaker
@Service
@RequiredArgsConstructor
public class OrderService {
    private final ProductServiceClient productClient;

    public Order placeOrder(PlaceOrderRequest request) {
        // Synchronous call — blocks until Product Service responds
        ProductResponse product = productClient.getProduct(request.getProductId());
        // Fails with FeignException if Product Service is down
        Order order = Order.create(request, product);
        return orderRepository.save(order);
    }
}
```

Resilience requirements for every synchronous call:
- **Timeout**: never wait indefinitely — set connection + read timeouts
- **Retry with backoff**: transient failures should retry with exponential backoff + jitter
- **Circuit breaker**: after N failures, stop calling and fail fast (see 13-reliability-patterns/)
- **Fallback**: return cached data or a safe default when the circuit is open

### gRPC

Better than REST for: internal service-to-service calls, strongly-typed contracts, streaming, low latency. See `02-api-design/03-grpc.md` for full details.

---

## 3. Asynchronous Communication

### Request-Reply Over Messaging

For async but still needing a response: use a reply topic/queue.

```
Producer                          Consumer
  │                                    │
  │──→ [request-queue] ──────────────→ │ (processes)
  │                                    │
  │←── [reply-queue] ←─────────────── │ (replies to correlationId)

// Headers: correlationId, replyTo queue
```

### Event-Driven (Fire and Forget)

Most microservice async communication: emit an event, don't wait for a response.

```java
@Service
public class OrderService {
    private final KafkaTemplate<String, Object> kafka;
    private final OrderRepository repository;

    @Transactional
    public Order placeOrder(PlaceOrderRequest request) {
        Order order = Order.create(request);
        repository.save(order);
        // Publish via Outbox pattern (see 11-messaging/03-event-driven-patterns.md)
        // Inventory and Payment services will react asynchronously
        outboxRepository.save(OutboxEvent.from("OrderCreated", order));
        return order;  // Return immediately — 202 Accepted to caller
    }
}
```

---

## 4. Service Discovery

In dynamic environments (containers, auto-scaling), service IPs change. Service discovery solves "where is Service B?"

### Client-Side Discovery

```
Service A asks Registry "where is Service B?"
Registry returns: [B1: 10.0.1.5:8080, B2: 10.0.1.6:8080]
Service A load balances and calls directly.

Pros: no extra hop; load balancer logic in client
Cons: every client needs discovery library (Eureka, Consul)

Netflix Eureka / Spring Cloud Discovery:
  // Service B registers itself:
  @SpringBootApplication
  @EnableDiscoveryClient
  public class ProductServiceApp { }

  // Service A discovers Service B:
  @FeignClient(name = "product-service")  ← "name" resolved via Eureka, not URL
  public interface ProductClient { ... }
```

### Server-Side Discovery

```
Service A → [Load Balancer / API Gateway] → Service B (LB queries registry)

AWS: Application Load Balancer + ECS Service Discovery
Kubernetes: Service (ClusterIP) + kube-proxy → DNS-based discovery
  Service A calls: http://product-service.default.svc.cluster.local:8080/v1/products
  Kubernetes DNS resolves to the ClusterIP, which routes to healthy pods

Pros: no discovery logic in clients; works with any language
Cons: extra hop through LB/proxy
```

### Kubernetes Service Discovery (Standard in Modern Systems)

```yaml
# product-service Kubernetes Service
apiVersion: v1
kind: Service
metadata:
  name: product-service
  namespace: default
spec:
  selector:
    app: product-service
  ports:
    - port: 8080

# From any pod in default namespace:
# http://product-service:8080 → routes to product-service pods
# http://product-service.default.svc.cluster.local:8080 → cross-namespace
```

---

## 5. Backend for Frontend (BFF) Pattern

Mobile, desktop, and third-party clients often need different response shapes. Instead of a single API that tries to serve everyone, create a BFF per client type.

```
Mobile App ──→ [Mobile BFF]  ← Aggregates calls, tailored for mobile (small payloads)
               ├── GET /users/{id}      → User Service
               ├── GET /orders/recent   → Order Service
               └── GET /notifications   → Notification Service
               Returns: compact, mobile-optimized JSON

Web App ──→    [Web BFF]     ← Aggregates calls, richer data for desktop
               ├── GET /users/{id}      → User Service
               ├── GET /orders          → Order Service
               └── GET /recommendations → ML Service
               Returns: full, feature-rich JSON

Third-Party ─→ [Public API Gateway]  ← Rate-limited, versioned, documented
```

```java
// Mobile BFF - Spring Boot
@RestController
@RequestMapping("/mobile/v1/dashboard")
@RequiredArgsConstructor
public class MobileDashboardController {
    private final UserServiceClient userClient;
    private final OrderServiceClient orderClient;
    private final NotificationServiceClient notificationClient;

    @GetMapping("/home/{userId}")
    public MobileHomeResponse getHome(@PathVariable UUID userId) {
        // Parallel calls to multiple services
        CompletableFuture<UserInfo> userFuture = CompletableFuture
            .supplyAsync(() -> userClient.getUser(userId));
        CompletableFuture<List<OrderSummary>> ordersFuture = CompletableFuture
            .supplyAsync(() -> orderClient.getRecentOrders(userId, 5));
        CompletableFuture<Integer> notifCountFuture = CompletableFuture
            .supplyAsync(() -> notificationClient.getUnreadCount(userId));

        return MobileHomeResponse.builder()
            .user(userFuture.join())
            .recentOrders(ordersFuture.join())
            .unreadNotifications(notifCountFuture.join())
            .build();
    }
}
```

---

## 6. Synchronous vs Asynchronous Decision Matrix

| Factor | Synchronous (REST/gRPC) | Asynchronous (Events/Queue) |
|--------|------------------------|----------------------------|
| **Response needed immediately** | ✅ Required | ❌ Not suitable |
| **Loose coupling** | ❌ Tight: caller needs receiver up | ✅ Independent uptime |
| **Horizontal fan-out** | ❌ N calls for N consumers | ✅ 1 event, N consumers (pub/sub) |
| **Replay past events** | ❌ Cannot | ✅ Yes (Kafka retention) |
| **Debugging difficulty** | Low (trace single call) | High (distributed trace across events) |
| **Load management** | ❌ Spike goes directly to receiver | ✅ Queue buffers spikes |
| **Data consistency** | Easier (immediate) | Eventual consistency |
| **Good for** | User-facing reads, checkout flow | Notifications, analytics, background processing |

---

## 7. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Synchronous chains cascade** | A calls B calls C; C's p99 = 500ms; A's p99 = 1.5s just from dependency chain | Circuit breakers; async where possible; set aggressive timeouts at each hop |
| **Service discovery stale cache** | Client-side discovery caches service addresses; node removed but cache not refreshed → calls to dead instance | Short TTL on discovery cache (30s); healthcheck endpoints; retry on connection failure |
| **BFF becoming a god layer** | Business logic migrates into BFF → BFF is now a monolith again | Keep BFF as aggregation/adaptation only; no domain business logic; domain stays in microservices |
| **Protocol mismatch** | REST vs gRPC vs events in the same service call chain → additional conversion overhead | Standardize communication protocols per tier; internal = gRPC; external = REST; async = Kafka |
| **Thundering herd on service startup** | New service instance announces to registry; discovery clients refresh immediately; all at once → spike to new instance | Warm-up period; traffic ramping (start with low weight, increase over 2min); readiness probes in K8s delay traffic until warm |

---

## 8. Interview Tradeoff Q&A

**Q: When do you choose synchronous versus asynchronous communication between services?**
> **Synchronous when**: the caller needs an immediate result to respond to its own caller (e.g., the user is waiting), the operation must succeed for the business flow to proceed without a complex saga (e.g., we must validate payment before confirming the order), or simplicity is more important than loose coupling at this scale. **Asynchronous when**: multiple services need to react to the same event (fan-out), the operation can be deferred (notification, analytics, inventory sync), loose coupling and independent availability are priorities, or you need to handle bursty load by buffering in a queue. Default to async where possible in microservices — it naturally decouples availability, but requires eventual consistency design.

**Q: How does Kubernetes service discovery work?**
> Kubernetes creates a virtual IP (ClusterIP) for each Service. The DNS addon (CoreDNS) creates a DNS record: `servicename.namespace.svc.cluster.local → ClusterIP`. kube-proxy on each node maintains iptables/IPVS rules that translate the ClusterIP to actual pod IPs, load balancing across healthy pods (per readiness probes). From any pod's perspective: they call `http://product-service:8080` → DNS resolves to ClusterIP → iptables routes to a healthy pod. No service registry client library required — it's built into the cluster DNS and network layer.

**Q: What is the BFF pattern and when do you use it?**
> Backend for Frontend: a separate API layer per client type (mobile BFF, web BFF, partner API). Each BFF aggregates and adapts multiple downstream microservice calls into a response optimized for that client's needs. Use BFF when: (1) different clients need very different response shapes (mobile needs compact, web needs rich); (2) you want to shield clients from microservice decomposition (the client calls one BFF endpoint, not 5 separate services); (3) you need per-client API evolution without affecting other clients; (4) parallel scatter-gather calls to downstream services are common. Caution: don't let business logic migrate into BFFs — they should be thin aggregation layers.

---

## 9. When NOT to Use Microservices Communication Patterns

- **Don't use service discovery (client-side) in Kubernetes**: K8s has built-in DNS-based discovery. Adding Eureka is redundant, adds a dependency and ops burden.
- **Don't make every service call async to avoid coupling**: async adds eventual consistency, makes debugging harder, and requires distributed tracing. Sync is simpler when the operation is user-facing and the dependency is reliable.
- **Don't build a BFF that contains domain logic**: it becomes a micro-monolith and re-creates the problems you were trying to solve.
