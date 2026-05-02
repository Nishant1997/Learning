# API Versioning, Pagination, and Rate Limiting

---

## 1. What It Is and the Problem It Solves

### API Versioning
APIs evolve. You add fields, rename them, change response shapes, or change behavior. The problem: existing clients break. Versioning lets the API evolve without breaking consumers.

### Pagination
APIs often expose collections with millions of records. Returning everything at once is a DoS on your own server. Pagination controls how much data is returned per request.

### Rate Limiting
Without limits, a single bad client (or attacker) can exhaust server resources for all other users. Rate limiting enforces fairness and protects the system from abuse and accidental DDoS.

---

## 2. How It Works

---

### API Versioning

#### Strategy 1: URL Path Versioning (Most Common)

```
GET /api/v1/users/42
GET /api/v2/users/42   ← new version, different response shape
```

- Visible in URL, easy to route at gateway/CDN level.
- Easy to deprecate: log v1 usage, sunset when traffic drops.
- Clients can cache and bookmark URLs without headers.
- **Downside**: "v1 forever" — old versions accumulate tech debt.

#### Strategy 2: Header Versioning

```
GET /api/users/42
Accept: application/vnd.example.v2+json
# OR
GET /api/users/42
API-Version: 2024-01-01   ← date-based (Stripe, GitHub approach)
```

- Cleaner URLs.
- Harder to test in browser; not cacheable at CDN unless Vary: header respected.
- Date-based versioning (Stripe style) makes timelines explicit.

#### Strategy 3: Query Parameter

```
GET /api/users/42?version=2
```

- Easy to test in browser.
- Leaks into logs, caches. Generally avoided for large APIs.

#### Non-Breaking vs Breaking Changes

```
Non-breaking (safe to deploy without versioning):
  ✅ Add new optional response field
  ✅ Add new optional request parameter
  ✅ Add new endpoint
  ✅ Add new enum value (if clients use default/unknown handling)
  ✅ Expand a constraint (e.g., max length 50 → 100)

Breaking (requires new version):
  ❌ Remove or rename a field
  ❌ Change field type (string → int)
  ❌ Change URL structure
  ❌ Change error response format
  ❌ Change authentication scheme
  ❌ Tighten a constraint (max length 100 → 50)
```

#### Deprecation Process

```
Phase 1: Introduce v2, mark v1 fields as deprecated
  Response header: Deprecation: true
  Response header: Sunset: Sat, 01 Jan 2026 00:00:00 GMT
  Response header: Link: </api/v2/users>; rel="successor-version"

Phase 2: Log v1 usage by client ID — notify clients with traffic

Phase 3: Return Sunset date, reduce support SLA for v1

Phase 4: Return 410 Gone on v1 after sunset date
```

---

### Pagination

#### Offset/Limit Pagination

```
GET /orders?offset=40&limit=20
# Returns rows 41-60

SQL:
SELECT * FROM orders ORDER BY created_at DESC LIMIT 20 OFFSET 40;
```

**How it works**: skip `offset` rows, return next `limit`.

**Problems:**
1. **Drift**: if a new order is inserted between page 1 and page 2 fetch, page 2 shifts — you either skip an item or see a duplicate.
2. **Performance**: `OFFSET 1000000 LIMIT 20` forces the DB to scan 1M rows and discard them. Very slow on large tables.
3. **No stable cursor**: you can't bookmark a specific position in a real-time collection.

**Good for**: small, slow-moving admin tables where random page access matters.

#### Cursor-Based (Opaque Token) Pagination

```
GET /orders?limit=20
→ { data: [...], nextCursor: "eyJpZCI6NjB9" }

GET /orders?limit=20&after=eyJpZCI6NjB9
→ { data: [...], nextCursor: "eyJpZCI6ODB9" }
```

Cursor encodes the last seen record's sort key (base64 encoded JSON, URL-safe):
```json
// eyJpZCI6NjB9 decodes to:
{"id": 60, "created_at": "2024-01-15T10:00:00Z"}
```

**SQL equivalent**:
```sql
SELECT * FROM orders
WHERE (created_at, id) < (:cursor_created_at, :cursor_id)
ORDER BY created_at DESC, id DESC
LIMIT 20;
```

This uses an index seek — O(log N) regardless of how far into the dataset you are.

**Benefits**: stable pagination, consistent performance, no drift.
**Limitations**: cannot jump to "page 5" directly; cursor must be valid.

#### Keyset Pagination (Explicit Fields)

```
GET /orders?after_id=60&after_created=2024-01-15T10:00:00Z&limit=20
```

Same as cursor but fields are explicit in URL. Easier to debug, slightly more coupled to schema.

#### Response Envelope

```json
{
  "data": [...],
  "pagination": {
    "nextCursor": "eyJpZCI6ODB9",
    "prevCursor": "eyJpZCI6NDB9",
    "hasNext": true,
    "hasPrev": true,
    "totalCount": 1547    ← optional, expensive — only include if needed
  }
}
```

**Avoid `totalCount` in cursor pagination**: it requires a `COUNT(*)` query which can be slow and inconsistent with the actual page data. Only include when absolutely necessary for UI.

---

### Rate Limiting

#### Algorithms

**Token Bucket** (Most common, recommended):
```
Bucket holds N tokens. Tokens added at rate R per second.
Each request consumes 1 token (or more for expensive operations).
If bucket empty → reject with 429.

Properties:
  - Allows bursting up to bucket capacity
  - Smooth average rate over time
  - Natural for "N requests per minute with burst"
```

**Leaky Bucket** (Smooth output):
```
Requests enter a queue (the "bucket") and are processed at a fixed rate.
If queue full → reject.

Properties:
  - No burst — output is strictly rate-limited
  - Good for protecting slow downstream services
  - Queue adds latency
```

**Fixed Window Counter**:
```
Count requests in a fixed time window (e.g., minute 0:00–0:59 = window 1).
If count > limit → reject.

Problem: boundary burst attack
  99 requests at 0:59 + 100 requests at 1:00 = 199 in 2 seconds
```

**Sliding Window Log**:
```
Store timestamp of each request.
Count requests in the last 60 seconds.
Accurate but high memory (store all timestamps).
```

**Sliding Window Counter** (Most practical):
```
Hybrid: combine current and previous window counts weighted by overlap.
current_count + prev_count * (1 - elapsed/window_size)

Memory-efficient, no boundary spikes, slightly approximate.
Used by Cloudflare, Redis rate-limit implementations.
```

#### Rate Limit Keys

What you rate-limit on determines the fairness model:

| Key | When to use | Risk |
|-----|------------|------|
| IP address | Public APIs, unauthenticated | Shared IPs (NAT, corporate proxy) |
| User ID | Authenticated APIs | Fair per-user |
| API key | Partner/developer APIs | Key theft shares the limit |
| User + endpoint | Fine-grained per-resource limits | More complex |
| User + tenant | SaaS multi-tenant | Tenant isolation |

#### Distributed Rate Limiting with Redis

```
Single-server rate limiting doesn't work with horizontal scaling
(each server counts independently — total across cluster N× the limit).

Redis Lua script (atomic read-increment-expire):

local key = KEYS[1]                  -- e.g., "rl:user:42:minute:2024-5-2-10-30"
local limit = tonumber(ARGV[1])
local window = tonumber(ARGV[2])     -- 60 seconds

local count = redis.call('INCR', key)
if count == 1 then
  redis.call('EXPIRE', key, window)  -- Set expiry only on first call
end
if count > limit then
  return 0                           -- Reject
else
  return 1                           -- Allow
end
```

#### Headers to Return

```
HTTP/1.1 429 Too Many Requests
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 0
X-RateLimit-Reset: 1714640700          ← Unix timestamp when window resets
Retry-After: 37                        ← Seconds until they can retry
Content-Type: application/json

{
  "type": "https://api.example.com/errors/rate-limit-exceeded",
  "title": "Rate Limit Exceeded",
  "status": 429,
  "detail": "100 requests per minute allowed. Reset in 37 seconds."
}
```

---

## 3. Available as a Service

| Service | Feature |
|---------|---------|
| **AWS API Gateway** | Built-in rate limiting (requests/second per stage/method), usage plans per API key |
| **Kong** | Rate limiting plugin (redis-backed), per consumer, per route, per service |
| **Nginx (limit_req_zone)** | Leaky-bucket rate limiting built-in |
| **Cloudflare Rate Limiting** | IP/cookie/header based, configurable windows |
| **Redis** | Custom token bucket / sliding window implementations |
| **Bucket4j** | Java library for token bucket rate limiting (in-process or Redis-backed) |
| **Resilience4j RateLimiter** | Java rate limiter integrated with Spring Boot |

---

## 4. How to Build From Scratch

### Token Bucket Rate Limiter (Java — in-process)

```java
public class TokenBucketRateLimiter {
    private final long capacity;             // Max tokens (burst limit)
    private final double refillRatePerMs;    // Tokens added per millisecond
    private double tokens;
    private long lastRefillTimestamp;

    public TokenBucketRateLimiter(long capacity, long refillPerSecond) {
        this.capacity = capacity;
        this.refillRatePerMs = refillPerSecond / 1000.0;
        this.tokens = capacity;
        this.lastRefillTimestamp = System.currentTimeMillis();
    }

    public synchronized boolean tryAcquire() {
        refill();
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;  // Allowed
        }
        return false;     // Rejected
    }

    private void refill() {
        long now = System.currentTimeMillis();
        double elapsed = now - lastRefillTimestamp;
        tokens = Math.min(capacity, tokens + elapsed * refillRatePerMs);
        lastRefillTimestamp = now;
    }
}

// Usage in Spring interceptor:
@Component
public class RateLimitInterceptor implements HandlerInterceptor {
    private final Map<String, TokenBucketRateLimiter> limiters = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        String userId = extractUserId(req);  // From JWT
        TokenBucketRateLimiter limiter = limiters.computeIfAbsent(userId,
            id -> new TokenBucketRateLimiter(100, 100)); // 100 req/s burst & sustained

        if (!limiter.tryAcquire()) {
            res.setStatus(429);
            res.setHeader("Retry-After", "1");
            return false;
        }
        return true;
    }
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Version N+1 accumulation** | v1, v2, v3... never sunset — maintenance burden exponentially grows | Enforce sunset policy: max 2 active versions; 6–12 month deprecation window |
| **Client caches old version URL** | CDN cached `/v1/users` response for hours | Set short `Cache-Control` TTL on versioned endpoints; use versioned URL as cache key |
| **Rate limit bypass via IP rotation** | Attacker rotates IPs to bypass IP-based limit | Add user-agent fingerprinting, require auth, use sliding window across attributes |
| **Redis rate limiter SPOF** | Redis down → can't check rate limits → allow all or block all | Fail-open (allow, log warning) for UX; fail-closed for security-sensitive endpoints |
| **Thundering herd after 429** | All rate-limited clients retry at exact Retry-After expiry simultaneously | Add jitter to Retry-After: `Retry-After: base + random(0, base)` |
| **Cursor tampering** | Client modifies cursor to skip authorization checks | Sign cursors (HMAC) or encrypt them; never trust raw cursor values |
| **Offset pushdown to DB** | Large offset causes full table scan | Keyset pagination; if offset required, use covering index |
| **totalCount on huge table** | COUNT(*) can take seconds on 100M row table | Estimate with `pg_class.reltuples` for Postgres; skip count unless explicitly asked |

---

## 6. Interview Tradeoff Q&A

**Q: What's the difference between rate limiting and throttling?**
> Rate limiting rejects requests above a threshold (hard cap — returns 429). Throttling slows requests down (delays processing, queues them) but doesn't necessarily reject them. Rate limiting protects the server; throttling shapes traffic flow. In practice, most "rate limiting" implementations at the API gateway level are hard-reject — throttling at the application level is less common and adds latency.

**Q: How would you design a distributed rate limiter for 100M users?**
> Token bucket per user, stored in Redis. Key: `rl:{userId}:{window}`. Atomic Lua script for read-increment-expire to avoid race conditions. For 100M users at 1M QPS: Redis can handle ~1M ops/sec per node; shard by userId hash across multiple Redis nodes. For very high throughput: use local in-process limiter (fast path) that periodically syncs with Redis (approximate but avoids Redis on every request). Alternatively: Nginx `limit_req` at the gateway before requests reach app servers.

**Q: Why is cursor pagination better than offset pagination?**
> Three reasons: (1) Stability — if items are inserted or deleted between pages, cursor pagination never skips or duplicates items; offset-based pagination drifts. (2) Performance — a keyset query (WHERE id < :cursor) uses an index seek, O(log N); offset forces the DB to count and skip N rows, degrading at O(N). (3) Consistency — the cursor represents a deterministic position; a client can serialize it, come back hours later, and resume from exactly where they left off. The tradeoff: no random page access and cursors must reference valid positions.

**Q: How do you prevent rate limit bypass?**
> Multiple defense layers: (1) Rate limit by user ID (not just IP) so that IP rotation doesn't help authenticated clients; (2) rate limit by API key for unauthenticated flows; (3) detect suspicious patterns: rapid key cycling, shared subnet patterns; (4) CAPTCHA challenges for browser-based flows; (5) short-lived tokens that must be re-issued (reduces stolen-key window). Defense in depth is key — no single limit is unbypassable.

---

## 7. When NOT to Use These Patterns

- **Cursor pagination when users need page-number navigation**: e-commerce catalogs showing "Page 5 of 200" require random access. Use offset with a fast covering index, limit page numbers to a reasonable max, and cache counts.
- **Rate limiting on internal service-to-service calls**: adds latency and complexity without meaningful security benefit inside a trusted network. Use circuit breakers and bulkheads for internal overload protection instead.
- **API versioning via query parameter for REST APIs**: pollutes URLs, leaks into logs, breaks caching. Use URL path versioning for public REST.
- **Sliding window log rate limiting at scale**: storing every request timestamp per user is memory-intensive. Sliding window counter approximation is good enough and 100x more memory-efficient.
