# API Gateway

---

## 1. What It Is and the Problem It Solves

An API Gateway is a single entry point for all client requests into a system. It sits between clients and backend services, acting as a reverse proxy with added intelligence.

**Without an API Gateway:**
- Each microservice must independently implement auth, rate limiting, logging, SSL, CORS, and routing.
- Clients must know about multiple service URLs (IP addresses, ports, protocols).
- Cross-cutting changes (add a new auth scheme, change rate limit) require modifying every service.
- No centralized visibility into API traffic.

**The API Gateway solves:**
- **Single entry point**: one URL (`api.example.com`) for all services.
- **Cross-cutting concerns extracted**: auth, rate limiting, routing, CORS, logging — once at the gateway, not in every service.
- **Protocol translation**: client speaks REST/JSON; backend speaks gRPC. Gateway translates.
- **Backend for Frontend (BFF)**: mobile and web can have different gateway routes tailored to their needs.

---

## 2. How It Works

### Core Responsibilities

```
Client
  │
  ▼
┌──────────────────────────────────────────────────────────┐
│                      API GATEWAY                          │
│                                                           │
│  1. TLS Termination                                       │
│     HTTPS → strip TLS → forward HTTP internally          │
│                                                           │
│  2. Authentication / Authorization                        │
│     Validate JWT signature + claims                       │
│     Verify API key against key store                      │
│     OAuth2 token introspection                            │
│                                                           │
│  3. Rate Limiting / Throttling                            │
│     Per-user / per-IP / per-API-key quota enforcement     │
│                                                           │
│  4. Request Routing                                       │
│     /api/users/* → User Service                          │
│     /api/orders/* → Order Service                        │
│     /api/products/* → Product Service                    │
│                                                           │
│  5. Request/Response Transformation                       │
│     Header injection (X-User-Id, X-Tenant-Id)            │
│     Body transformation (JSON ↔ XML, REST ↔ gRPC)        │
│     Response aggregation (combine 2 service calls)        │
│                                                           │
│  6. Observability                                         │
│     Access logs, metrics (latency, error rate, RPS)       │
│     Distributed trace context injection                   │
│                                                           │
│  7. Caching                                               │
│     Cache GET responses at gateway layer                  │
│                                                           │
│  8. Circuit Breaker / Retry                               │
│     Do not hammer a failing backend                       │
└──────────────────────────────────────────────────────────┘
  │            │             │
  ▼            ▼             ▼
User Svc   Order Svc   Product Svc
```

### Request Routing Patterns

**Path-based routing:**
```
GET /api/v1/users/42        → User Service:8081
GET /api/v1/orders/99       → Order Service:8082
GET /api/v1/products/search → Product Service:8083
POST /api/v1/payments       → Payment Service:8084
```

**Header-based routing:**
```
X-Feature-Flag: new-checkout → New Checkout Service (canary)
X-API-Version: v2           → V2 handler
```

**Method-based routing (BFF):**
```
GET  /api/feed  (mobile)  → light response (title, thumbnail only)
GET  /api/feed  (web)     → full response (all fields) via different route rule
```

### Authentication at the Gateway

The most common and correct pattern: **gateway validates tokens; services trust the gateway**.

```
Client
  │ Authorization: Bearer eyJ...
  │
  ▼
API Gateway
  │  1. Verify JWT signature (using public key / JWKS endpoint)
  │  2. Check claims: expiry, issuer, audience
  │  3. Check token revocation (optional: Redis blocklist)
  │  4. Extract user ID, roles
  │  5. Inject: X-User-Id: 42, X-User-Roles: admin,reader
  │
  ▼
Backend Service (trusts X-User-Id — no token validation needed)
```

**JWKS (JSON Web Key Set):** Auth server publishes public keys at `/.well-known/jwks.json`. Gateway fetches and caches them. Validates JWT signatures without calling auth server per request.

### Backend for Frontend (BFF) Pattern

```
Mobile App  → Mobile Gateway  (optimized for bandwidth, minimal payloads)
Web App     → Web Gateway     (richer data, server-side rendered aggregation)
Third Party → Public Gateway  (rate-limited, versioned, documented)

Each BFF can:
- Aggregate multiple service responses into one
- Transform data shapes specific to each client type
- Apply different auth and rate limit rules
- Version independently
```

### Request Aggregation (Gateway Composition)

```
Client: GET /homepage

Gateway calls all in parallel:
  User Service: GET /users/42 → { name, avatar }
  Feed Service: GET /feed?userId=42 → [posts...]
  Notifications: GET /notifications?userId=42 → [notifs]

Gateway assembles and returns:
{
  "user": { "name": "Alice", "avatar": "..." },
  "feed": [...],
  "notifications": [...]
}
```

This eliminates 3 round trips from the client to the backend.

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **AWS API Gateway (REST/HTTP)** | Fully managed; request validation, JWT authorizer, Lambda/ALB/private integrations, usage plans, caching |
| **AWS API Gateway (WebSocket)** | Persistent WebSocket connections at scale; route to Lambda by message type |
| **Kong Gateway** | OSS + Enterprise; plugin ecosystem (auth, rate limit, logging, transformations, tracing); Kubernetes ingress |
| **Kong Konnect** | Managed Kong with unified control plane |
| **Apigee (Google Cloud)** | Enterprise-grade; analytics, monetization, developer portal |
| **Azure API Management** | Policies (XML-based), developer portal, subscription keys, caching |
| **Nginx** | Config-driven gateway; `proxy_pass`, `rewrite`, `limit_req`, auth_request module |
| **Envoy** | Programmable L7 proxy; control plane (Istio uses Envoy as data plane); best for service mesh ingress |
| **Traefik** | Kubernetes-native; auto-discovers ingress routes from annotations; Let's Encrypt, middleware chaining |
| **KrakenD** | High-performance stateless gateway; declarative JSON config; aggregation built-in |

---

## 4. How to Build From Scratch

### Minimal Reverse Proxy Gateway (Java — Spring Cloud Gateway)

```java
// application.yml — declarative routing
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://user-service         # lb:// = load-balanced via service discovery
          predicates:
            - Path=/api/v1/users/**
          filters:
            - StripPrefix=2              # /api/v1/users/42 → /users/42 to backend
            - AddRequestHeader=X-Gateway-Source, production
            - AuthFilter                 # Custom filter below

        - id: order-service
          uri: lb://order-service
          predicates:
            - Path=/api/v1/orders/**
            - Method=GET,POST
          filters:
            - RateLimiter=redis-rate-limiter  # Built-in Redis rate limiter
```

```java
// Custom JWT auth filter
@Component
public class AuthFilter implements GatewayFilter, Ordered {

    private final JwtValidator jwtValidator;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String token = exchange.getRequest().getHeaders()
            .getFirst(HttpHeaders.AUTHORIZATION);

        if (token == null || !token.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        return jwtValidator.validate(token.substring(7))
            .flatMap(claims -> {
                // Inject user context for downstream services
                ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header("X-User-Id", claims.getUserId())
                    .header("X-User-Roles", String.join(",", claims.getRoles()))
                    .build();
                return chain.filter(exchange.mutate().request(mutatedRequest).build());
            })
            .onErrorResume(e -> {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            });
    }

    @Override
    public int getOrder() { return -1; }  // Run before other filters
}
```

### Kong Configuration (Declarative)

```yaml
# kong.yaml
services:
  - name: user-service
    url: http://user-service:8081
    routes:
      - paths: ["/api/v1/users"]
        methods: ["GET", "POST", "PUT", "DELETE"]

plugins:
  - name: jwt                          # Auth
    service: user-service
  - name: rate-limiting                # Rate limiting
    service: user-service
    config:
      minute: 100
      policy: redis
      redis_host: redis
  - name: prometheus                   # Metrics
  - name: request-transformer          # Inject headers
    config:
      add:
        headers: ["X-Gateway: production"]
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Gateway as SPOF** | Single gateway instance → all traffic fails | Deploy multiple gateway instances behind a load balancer; use managed HA gateways |
| **Gateway bottleneck** | All traffic flows through gateway; CPU/memory saturated | Horizontal scale; profile hot plugins (auth, rate limit); keep gateway logic lightweight |
| **Latency amplification** | Gateway adds 5–20ms per request; stacks on top of service latency | Profile with and without gateway; cache JWKS locally; use async rate limit check |
| **Bypass attack** | Client discovers internal service URL and calls it directly, bypassing gateway auth | Internal services only accessible on private network/VPC; no direct internet exposure |
| **JWT clock skew** | Gateway clock and token issuer clock differ; valid tokens rejected as expired | Allow ±30s clock skew in JWT validation; sync server clocks with NTP |
| **Route confusion** | `/api/users/me` matched by both user-service and profile-service rules | Route rules must be ordered; more specific paths before wildcards |
| **Token revocation gap** | JWT revoked (user logs out) but gateway caches JWKS; revoked token works until expiry | Short JWT expiry (15min) + refresh tokens; maintain revocation list in Redis; gateway checks on every request |
| **Cascading failure** | Backend service slow; gateway queues requests; connection pool fills; other services starved | Per-route timeout + circuit breaker at gateway; bulkhead pools per service |

---

## 6. Interview Tradeoff Q&A

**Q: What is the difference between an API Gateway and a load balancer?**
> A load balancer distributes traffic across identical server instances — it routes at L4/L7 but doesn't understand application semantics. An API gateway routes to *different* services based on request content (path, headers), enforces cross-cutting API concerns (auth, rate limiting, transformation), and provides API lifecycle management. In production, they're layered: external load balancer → API gateway → internal load balancer per service pool. Some services (AWS ALB) blur the line with path-based routing, but a true API gateway handles auth, transformation, and aggregation that a load balancer doesn't.

**Q: Why validate JWT at the gateway rather than in every service?**
> Centralizing JWT validation at the gateway: (1) eliminates duplication — each service would need the same validation logic; (2) allows backend services to be dumb and trust forwarded identity headers; (3) centralized revocation checking (if you add it); (4) a single update to the validation logic applies everywhere. The tradeoff: services must trust that the gateway has been properly configured and the headers haven't been spoofed (mitigated by running services only on a private network inaccessible directly).

**Q: When would you use a BFF (Backend for Frontend) pattern?**
> When different client types have fundamentally different data needs: mobile apps need compact responses (limited battery/bandwidth), web apps need richer data for server-side rendering, third-party partners need a stable versioned API. A single API becomes a compromise for all. BFFs let each team optimize independently: the mobile team owns the mobile BFF, the web team owns the web BFF. The backend services remain stable and team-owned; the BFF is a thin aggregation/transformation layer owned by the frontend team.

**Q: How would you handle an API gateway failure?**
> Defense in depth: (1) Run multiple gateway replicas behind a load balancer — LB detects unhealthy gateway instance and removes it; (2) Use circuit breakers in gateway to prevent cascading; (3) Maintain a static fallback page at the load balancer level; (4) For critical internal traffic, services can be configured to accept mTLS-authenticated direct calls as a last resort (bypass gateway) during gateway outages. Most managed gateways (AWS API GW, Kong in HA mode) are self-healing.

---

## 7. When NOT to Use an API Gateway

- **As a computation layer**: avoid business logic in the gateway. Aggregating 2 calls for a specific UI is borderline; implementing business rules (pricing calculations, workflow decisions) in the gateway is wrong — it creates a hidden monolith.
- **For internal service-to-service calls**: gateway overhead is unjustified for internal RPC. Service mesh (Envoy sidecar) handles internal auth, retries, and observability without a central gateway bottleneck.
- **As the only security layer**: a gateway is not a firewall. It's the API security layer but shouldn't be the *only* layer. Services should still validate inputs and apply authorization at their own boundary.
- **Gateway-per-team without coordination**: splitting into too many gateways without a unified routing strategy creates a fragmented landscape. Worse: each team builds auth differently in their gateway — inconsistent security.
