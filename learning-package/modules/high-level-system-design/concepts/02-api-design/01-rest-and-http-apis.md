# REST and HTTP API Design

---

## 1. What It Is and the Problem It Solves

REST (Representational State Transfer) is an architectural style for distributed hypermedia systems, defined by Roy Fielding in 2000. It provides a uniform contract for how clients and servers communicate over HTTP without coupling them to implementation details.

**The problem it solves:**
- Before REST: RPC (SOAP, CORBA) tightly coupled client and server to specific procedure signatures and formats. Every change broke clients.
- REST's uniform interface (resources, HTTP methods, status codes) means clients and servers evolve independently.
- HTTP-native: caching, proxies, CDNs all work with REST without extra configuration.

**What REST is NOT**: REST is an architectural style, not a protocol. Most "REST APIs" in production are actually REST-ish — they use HTTP and JSON but violate some REST constraints (especially HATEOAS). That's fine in practice.

---

## 2. How It Works

### The 6 REST Constraints

| Constraint | Meaning | Practical Impact |
|------------|---------|-----------------|
| Client-Server | Concerns separated | Frontend/backend can evolve independently |
| Stateless | Each request self-contained | No server-side session state; enables horizontal scaling |
| Cacheable | Responses can be cached | HTTP caching headers work natively |
| Uniform Interface | Standard resource + method contract | Clients don't need service-specific knowledge |
| Layered System | Intermediaries (proxies, gateways) allowed | CDN, load balancers transparent to client |
| Code on Demand (optional) | Server can send executable code (JS) | Rarely used in backend APIs |

### Resource Modeling

Resources are nouns, not verbs. HTTP methods express the action.

```
# BAD (RPC-style)
POST /getUser?id=42
POST /createOrder
POST /deleteProduct?id=5

# GOOD (REST)
GET    /users/42
POST   /orders
DELETE /products/5
```

### HTTP Method Semantics

| Method | Safe | Idempotent | Body | Use |
|--------|------|-----------|------|-----|
| GET | ✓ | ✓ | No | Retrieve resource |
| HEAD | ✓ | ✓ | No | Retrieve headers only (check existence) |
| PUT | ✗ | ✓ | Yes | Replace entire resource |
| PATCH | ✗ | ✗ (by default) | Yes | Partial update |
| POST | ✗ | ✗ | Yes | Create resource / non-idempotent actions |
| DELETE | ✗ | ✓ | No | Remove resource |
| OPTIONS | ✓ | ✓ | No | CORS preflight, capability discovery |

**Safe** = no side effects. **Idempotent** = multiple identical requests same result as one.

### URL Design Rules

```
# Collections and members
GET    /orders            → list all orders
POST   /orders            → create a new order
GET    /orders/123        → get order 123
PUT    /orders/123        → replace order 123
PATCH  /orders/123        → partial update order 123
DELETE /orders/123        → delete order 123

# Nested resources (use sparingly — max 2 levels)
GET    /orders/123/items  → items within order 123
POST   /orders/123/items  → add item to order 123

# Actions that don't map to CRUD — use sub-resource nouns
POST   /orders/123/cancellation   → cancel order (not /cancelOrder)
POST   /accounts/456/activation   → activate account

# Filtering, sorting, pagination — query params
GET /orders?status=pending&sort=createdAt&order=desc&page=2&size=20
```

### Status Codes — The Right Ones to Use

```
2xx — Success
  200 OK              — general success, response body present
  201 Created         — resource created; include Location header with new URL
  204 No Content      — success, no body (DELETE, PUT with no return)
  202 Accepted        — async: request accepted, processing deferred

3xx — Redirect
  301 Moved Permanently — resource permanently at new URL; update bookmarks
  302 Found             — temporary redirect (default GET; POST may be reissued as GET)
  304 Not Modified      — cache is fresh; no body needed

4xx — Client Error
  400 Bad Request      — malformed JSON, constraint violation, validation failure
  401 Unauthorized     — authentication required / failed (misleading name — it's really "unauthenticated")
  403 Forbidden        — authenticated but lacks permission
  404 Not Found        — resource doesn't exist
  405 Method Not Allowed — HTTP method not supported on this endpoint
  409 Conflict         — state conflict (duplicate email, version mismatch, optimistic lock)
  410 Gone             — resource permanently deleted (useful for deleted soft-delete records)
  422 Unprocessable Entity — semantically invalid request (validation error detail in body)
  429 Too Many Requests — rate limit exceeded; include Retry-After header

5xx — Server Error
  500 Internal Server Error — unexpected server failure
  502 Bad Gateway           — upstream service returned invalid response
  503 Service Unavailable   — server overloaded or down (include Retry-After if known duration)
  504 Gateway Timeout       — upstream didn't respond in time
```

### Idempotency Keys

POST is not idempotent. Network retries can create duplicate resources (double-charge, double-order). Solution: **client-provided idempotency key**.

```
POST /payments
Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000
Content-Type: application/json

{"amount": 100, "currency": "USD", "card": "tok_abc"}
```

Server stores: `(idempotency_key → result)`. If same key received again, return cached result instead of processing again. Key expires after 24h.

### Pagination

| Strategy | How | Pros | Cons |
|----------|-----|------|------|
| **Offset/Limit** | `?page=2&limit=20` or `?offset=40&limit=20` | Simple, random access | Drift: items inserted/deleted between pages cause missed/duplicate items; slow at high offsets (DB scans all rows) |
| **Cursor** | `?after=eyJpZCI6MTIzfQ==` (opaque base64 token) | Stable pagination, no drift | No random page jumps; cursor must be valid |
| **Keyset** | `?after_id=123&after_created=2024-01-01` | Efficient — uses index seek | Items must be sortable by a unique key |

**Recommendation**: Use cursor/keyset for large datasets and real-time data. Use offset for small admin tables where random access matters.

### Error Response Format

Consistent error format is as important as the happy path:

```json
{
  "type": "https://api.example.com/errors/validation-failed",
  "title": "Validation Failed",
  "status": 422,
  "detail": "One or more fields failed validation",
  "instance": "/orders/create",
  "traceId": "abc123",
  "errors": [
    {"field": "email", "message": "Invalid email format"},
    {"field": "amount", "message": "Must be greater than 0"}
  ]
}
```

RFC 7807 (Problem Details for HTTP APIs) standardizes this structure.

---

## 3. Available as a Service

| Tool/Service | Use |
|-------------|-----|
| **AWS API Gateway (REST)** | Fully managed; request validation, auth, caching, throttling, OpenAPI import |
| **Kong / KrakenD** | OSS API gateway with plugin ecosystem |
| **OpenAPI 3.x (Swagger)** | API contract definition — generate client SDKs, docs, server stubs |
| **Postman / Insomnia** | API development, testing, mock servers |
| **FastAPI / Spring MVC / Express** | Framework-level REST implementation |

---

## 4. How to Build From Scratch

### REST API in Spring Boot (Java)

```java
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    // GET /api/v1/orders?status=pending&page=0&size=20
    @GetMapping
    public ResponseEntity<Page<OrderDto>> listOrders(
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = DESC) Pageable pageable) {
        return ResponseEntity.ok(orderService.findAll(status, pageable));
    }

    // POST /api/v1/orders
    @PostMapping
    public ResponseEntity<OrderDto> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        OrderDto order = orderService.create(request, idempotencyKey);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(order.getId()).toUri();
        return ResponseEntity.created(location).body(order);  // 201 + Location header
    }

    // PATCH /api/v1/orders/123 — partial update
    @PatchMapping("/{id}")
    public ResponseEntity<OrderDto> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderRequest request) {
        return ResponseEntity.ok(orderService.update(id, request));
    }

    // DELETE /api/v1/orders/123
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        orderService.delete(id);
        return ResponseEntity.noContent().build();  // 204
    }
}
```

### Versioning Strategies

```
# URL versioning — simplest, most visible
GET /api/v1/users/42
GET /api/v2/users/42   ← new version breaks contract

# Header versioning — URL stable, version in header
GET /api/users/42
Accept: application/vnd.example.v2+json

# Query param — easy to test in browser
GET /api/users/42?version=2

# Recommendation: URL versioning for public APIs (visible, cacheable, simple)
#                 Header versioning for internal APIs (cleaner URLs)
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Double POST on retry** | Client retries failed POST; server processed first attempt | Idempotency keys on mutating endpoints |
| **Inconsistent error format** | Different teams return errors differently | Define and enforce a global error response schema (RFC 7807) |
| **Leaking internal details in 500s** | Stack traces in error body | Log full exception server-side; return opaque error ID to client |
| **N+1 in list endpoints** | GET /orders returns 20 orders; each fetches user separately = 21 queries | Eager loading, batch fetch, sparse fieldsets, or GraphQL |
| **Unbounded list response** | GET /orders returns all 50M records | Mandatory pagination; set max page size; refuse requests without pagination |
| **Offset pagination drift** | Items inserted between paginated requests cause duplicates/skips | Cursor-based pagination for real-time data |
| **PATCH semantics ambiguity** | Is PATCH null = remove the field or leave unchanged? | Document clearly; use JSON Merge Patch (RFC 7396) or JSON Patch (RFC 6902) |
| **Verb in URL** | `/getOrder`, `/processPayment` — breaks REST | Map actions to sub-resource nouns: `/orders/123/cancellation`, `/payments/123/capture` |
| **Using 200 for errors** | `{"status":"error","message":"not found"}` with HTTP 200 | Breaks HTTP infrastructure (caches, monitors). Always use correct HTTP status codes |

---

## 6. Interview Tradeoff Q&A

**Q: What is idempotency and why does it matter for API design?**
> Idempotency means making the same request multiple times has the same effect as making it once. It matters because networks are unreliable — clients retry timed-out requests without knowing if the first attempt succeeded. GET, PUT, DELETE are inherently idempotent (or should be designed to be). POST is not. You make POST idempotent by having clients supply an idempotency key (UUID) that the server uses to deduplicate — if the key has been seen, return the cached response. Stripe, Adyen, and every major payment API uses idempotency keys.

**Q: When would you use PATCH vs PUT?**
> PUT replaces the entire resource — the client sends all fields, and the server state becomes exactly that. PATCH sends only the changed fields. Use PUT when clients always have the full representation (simple CRUD admin APIs). Use PATCH when: (a) resource is large and sending the whole thing is wasteful, (b) concurrent updates — PATCH allows optimistic field-level locking, (c) you want to distinguish "client didn't send this field" from "client set this field to null". RFC 6902 (JSON Patch) and RFC 7396 (JSON Merge Patch) formalize PATCH semantics.

**Q: How do you handle breaking vs non-breaking API changes?**
> Non-breaking (additive): add new optional fields, new endpoints, new optional query params — safe to deploy without versioning. Breaking: rename/remove fields, change field types, change status codes, change URL structure — requires a new version. Strategy: (1) version in URL (`/v2/`); (2) support `v1` for at minimum 12–18 months; (3) log usage of deprecated versions to track when you can sunset; (4) use `Sunset` and `Deprecation` HTTP headers to signal to clients.

**Q: REST vs RPC — when would you choose RPC (gRPC) over REST?**
> REST shines for: public APIs, resource-oriented domains, team/consumer decoupling, HTTP caching. gRPC (RPC) shines for: high-throughput internal microservice calls (binary Protobuf is smaller than JSON), streaming (server/client/bidirectional), strong schema contract enforced at compile time, polyglot environments where you generate typed clients. Most companies use REST for external APIs and gRPC for internal microservice meshes.

---

## 7. When NOT to Use REST

- **Complex queries across multiple resources**: REST requires multiple round trips or overfetching. GraphQL is better for this (mobile apps, complex UI data requirements).
- **High-frequency internal RPC**: each REST call has HTTP header overhead. gRPC with Protobuf is 5–10x more bandwidth-efficient for internal service mesh calls.
- **Event-driven or streaming interactions**: REST is synchronous request-response. Use WebSocket, SSE, or message queues for push/stream scenarios.
- **Deeply nested operations**: `/teams/1/projects/2/sprints/3/tasks/4/comments/5` — REST nesting becomes unwieldy. Flatten or use GraphQL.
