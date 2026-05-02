# CDN and Edge Computing

---

## 1. What It Is and the Problem It Solves

A **CDN (Content Delivery Network)** is a globally distributed network of servers (Points of Presence — PoPs) that cache and serve content close to users, reducing latency and origin server load.

Without a CDN:
- A user in Tokyo requesting content from a server in Virginia waits ~150ms just for the round trip.
- Every user on the internet hits your origin servers — you need enormous origin capacity.
- A traffic spike (product launch, viral content) can bring down your origin.

**CDN solves:**
- **Latency**: serve from a PoP ~5–30ms away instead of ~150ms to origin.
- **Origin offload**: 80–95% of traffic served from CDN cache — origin handles only cache misses.
- **Reliability**: CDN PoPs absorb traffic spikes; origin is shielded.
- **DDoS protection**: CDN absorbs and scrubs volumetric attacks at the edge before they reach origin.

**Edge Computing** extends the CDN by running code at PoPs — not just serving cached content but executing logic globally, close to users.

---

## 2. How It Works

### CDN Request Flow

```
User (Tokyo)
  │
  ▼ DNS resolves api.example.com → Tokyo PoP IP (GeoDNS / Anycast)
Tokyo PoP
  │ Cache HIT?
  │  YES → Serve immediately (5ms)
  │  NO  → Forward request to origin
           │
           ▼ Origin (Virginia)
           Returns response + Cache-Control headers
           PoP caches it
           PoP serves it to user (150ms this first time)
  │ Next user in Tokyo for same asset → 5ms (from cache)
```

### Pull CDN vs Push CDN

**Pull CDN (most common):**
```
CDN is lazy — it only fetches from origin on cache miss.
First request for a resource: cache miss → fetch from origin → cache it.
Subsequent requests: served from edge cache.

Best for: dynamic content, unknown access patterns, large asset libraries.
```

**Push CDN:**
```
You proactively push assets to edge nodes before users request them.
Use the CDN's API to upload: POST /upload with your assets.
CDN stores at all or selected PoPs.

Best for: known assets (software releases, static site files),
         scenarios where first-request latency is unacceptable.
Examples: Akamai NetStorage, AWS S3 + CloudFront (pre-warming).
```

### Cache-Control — The Key HTTP Headers

```
# Origin response tells CDN and browsers how to cache:

Cache-Control: public, max-age=86400, stale-while-revalidate=3600
  │             │       │              └─ Serve stale for 1h while revalidating in background
  │             │       └─ Cache for 24 hours
  │             └─ Any cache (CDN, browser) may store this
  └─ Header name

Cache-Control: private, no-store
  │             └─ Tells CDN NOT to cache (user-specific data)
  └─ Only browser may cache, CDN must not

Vary: Accept-Encoding, Accept-Language
  └─ Different cache entry per value (compressed vs not, en vs fr)

ETag: "abc123"
  └─ Conditional requests: If-None-Match: "abc123" → 304 Not Modified if unchanged

Last-Modified: Wed, 01 May 2024 10:00:00 GMT
  └─ Conditional requests: If-Modified-Since: → 304 if not modified
```

### Cache Invalidation

The hardest problem in distributed caching.

**Option 1: TTL-based expiry**
```
Set max-age=3600. Content expires after 1 hour.
Simple. Stale content for up to TTL duration after update.
```

**Option 2: Versioned URLs (Cache Busting)**
```
Instead of: /static/app.js?v=1 (cache too long: old version served)
Use:        /static/app-a3f9e.js  (hash in filename changes on every build)

New deploy = new URL = CDN has never seen it = always fresh
Old URL in bookmarks → gets 404 or redirect

Best practice for CSS/JS/images with long max-age.
```

**Option 3: Explicit CDN API Cache Purge**
```
POST https://api.cloudflare.com/client/v4/zones/{zone_id}/purge_cache
{ "files": ["https://example.com/api/products/42"] }

Or purge by tag:
{ "tags": ["product-42", "category-electronics"] }  ← Requires CDN tag support
```

**Option 4: Surrogate-Control / Cache-Tag Headers**
```
Origin response:
  Surrogate-Key: product-42 category-electronics  (Fastly)
  Cache-Tag: product-42                            (Cloudflare)

When product 42 is updated:
  API call to CDN: "purge all edges with tag product-42"
  Only that specific resource is invalidated — not entire cache
```

### Edge Computing

Beyond caching, modern CDNs let you execute code at the PoP.

```
User Request (Tokyo)
  │
  ▼ PoP executes your edge function (< 1ms start, ~5ms total)
    - A/B test logic: route 10% to variant
    - Auth token validation (JWT check at edge)
    - Request rewriting / redirects
    - Personalization (inject user context)
    - Feature flag evaluation
    - Bot detection
    - Image resizing on-the-fly
  │
  ▼ Forward to origin only if needed (or respond directly from edge)
```

**Edge runtime constraints vs traditional server:**
| | Traditional Server | Edge Worker |
|--|--|--|
| Cold start | 100ms–10s | <1ms (V8 Isolates) |
| Memory | GBs | 128MB limit |
| Execution time | Unlimited | 5–50ms limit |
| File system | Full | None (read-only limited) |
| Node.js APIs | All | Subset (Fetch, Crypto, KV) |
| Deployment | Per region | Global (every PoP) |

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **AWS CloudFront** | Global CDN; Lambda@Edge for edge code (Node.js); CloudFront Functions (JS, cheaper/faster); signed URLs/cookies; Origin Shield to protect origin; HTTP/3 QUIC |
| **Cloudflare CDN + Workers** | Fastest edge network; Workers = V8 isolates globally; Workers KV for distributed key-value; R2 for edge object storage; image resizing; DDoS protection built-in |
| **Akamai** | Largest CDN by PoP count (~340,000); EdgeWorkers; Kona WAF; enterprise-grade SLAs |
| **Fastly** | Real-time purging (~150ms globally); Compute@Edge (WASM); Fiddle editor for VCL debugging; stale-while-revalidate native |
| **Azure CDN / Front Door** | Integrated with Azure; WAF, DDoS, global anycast; AF Functions for edge logic |
| **GCP Cloud CDN + Cloud Run** | Integrated with GCP LB; serverless edge containers via Cloud Run on Serverless NEG |

---

## 4. How to Build From Scratch (Conceptual)

A CDN from scratch requires: PoP infrastructure worldwide, BGP anycast for routing, distributed cache, origin shield. You don't build this — but understanding the internals matters.

**Key component: edge cache**
```
Incoming request: GET /assets/banner.jpg

1. Determine cache key:
   hash(URL + Vary-relevant-headers) → "key-abc123"

2. Lookup in local cache (in-memory LRU):
   HIT  → return cached response, update LRU order
   MISS → proceed

3. Lookup in shared edge cache (shared memory / L2 disk):
   HIT  → return, populate L1
   MISS → proceed

4. Request coalescing (thundering herd prevention):
   If multiple requests for same uncached resource arrive simultaneously:
   Only ONE request goes to origin; others wait and get the result.
   Lock: key_in_flight.put(cacheKey, inflight_future)

5. Fetch from origin:
   Forward request → receive response → parse Cache-Control → cache if cacheable

6. Serve response
```

### Cache Key Design (for CDN configuration)

```
Default key: scheme + host + path + query string
  https://example.com/search?q=java

Custom key (add variation):
  + Cookie: User-Timezone  → different cache per timezone
  + Header: Accept-Language → different cache per language
  + Header: X-Device-Type  → mobile vs desktop

Stripping:
  Remove tracking params from cache key: ?utm_source, ?fbclid
  (but still pass them to origin for analytics — don't strip from request)
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Cache poisoning** | Attacker injects malicious content into CDN cache via crafted request | Normalize URL before caching; validate redirects; use signed URLs for sensitive paths |
| **Stale content served after update** | High TTL means CDN continues serving old version | Cache busting (versioned filenames) for static assets; low TTL + stale-while-revalidate for API responses |
| **Vary header explosion** | `Vary: Cookie` creates unique cache entry per cookie value → 0% cache hit rate | Never set `Vary: Cookie` on CDN-cached responses; strip unneeded Vary dimensions; use cookie-less domains for assets |
| **Origin unavailable with no fallback** | CDN proxies request to origin; origin is down; CDN returns 502 | `stale-if-error` header: serve stale content even if origin errors; CDN-level origin health checks |
| **Cache stampede at TTL expiry** | Millions of CDN edge nodes simultaneously fetch from origin when cached item expires | Lock (request coalescing per PoP); stale-while-revalidate (serve stale, refresh in background); jitter on TTL |
| **Edge function timeout** | Complex edge logic exceeds 50ms limit; request fails | Keep edge functions ultra-simple; offload heavy logic to origin or separate async path |
| **Incorrectly cached private data** | API response missing `Cache-Control: private` → CDN serves user A's data to user B | Audit all API responses for Cache-Control; add response header policy at gateway |
| **DNS-level CDN bypass** | Customer knows the origin IP and hits it directly, bypassing CDN and its DDoS protection | Firewall origin to only accept connections from CDN IP ranges; use CDN tunnel (Cloudflare Tunnel, AWS PrivateLink) |

---

## 6. Interview Tradeoff Q&A

**Q: How do you handle cache invalidation when a product price changes?**
> Strategy depends on SLA. If eventual consistency (minutes) is acceptable: low TTL (5min) + stale-while-revalidate. For immediate consistency: use surrogate keys / cache tags — each product API response is tagged with `product-{id}`; when price changes, the backend calls the CDN purge API with that tag (Fastly does this in ~150ms globally, Cloudflare in <300ms). For really sensitive data (prices in checkout): don't cache at CDN — only cache catalog browsing pages, not checkout or cart.

**Q: What is the difference between CDN and edge computing?**
> A CDN fundamentally caches and serves static or cacheable responses closer to users. Edge computing lets you execute application logic at the same globally distributed PoPs — making real-time decisions, personalizing responses, validating tokens, or transforming requests before they ever reach origin. CDN = data close to users. Edge = computation close to users. Modern CDN platforms (Cloudflare Workers, Fastly Compute@Edge) blur this distinction by providing both on the same infrastructure.

**Q: Should you cache API responses on a CDN?**
> Yes, with care. Public, non-personalized API responses (product catalog, article listings, search results) can be cached with appropriate TTLs. Rules: (1) Set `Cache-Control: public` explicitly — never rely on defaults; (2) Use versioned cache busting for immutable content; (3) Set `Vary` headers carefully — `Vary: Accept-Encoding` is fine; `Vary: Cookie` destroys cache hit rate; (4) Never cache responses with user-specific data unless you're extremely certain of the cache key; (5) Monitor CDN cache hit ratio — target >80% for static assets, >50% for cacheable API endpoints.

**Q: How would you design a system to handle 10M concurrent users globally with low latency?**
> Multi-region origin + CDN in front. (1) CloudFront or Cloudflare as global CDN — static assets served from PoP (~5ms); (2) API requests: CDN routes to nearest regional origin via geo-routing; (3) Each region: ALB → auto-scaling app servers → regional read replicas; (4) Caching strategy: CDN for cacheable content (TTL 5min–24h), Redis per region for session/computed data; (5) Edge computing: A/B tests, auth at edge to cut origin load; (6) Origin shield: CDN consolidates cache misses through a single shield PoP per region before hitting origin — origin sees 1/100th of the traffic.

---

## 7. When NOT to Use CDN

- **User-specific or highly dynamic API responses**: responses containing user data (orders, profile, cart) must not be cached by CDN. Send `Cache-Control: private, no-store` or serve via a path that bypasses CDN altogether.
- **WebSocket/streaming APIs**: CDN doesn't cache or help with persistent connections. Go to origin directly (exclude WebSocket paths from CDN, or use CDN WebSocket passthrough mode).
- **Edge functions for complex business logic**: edge workers have strict limits (50ms, no DB connections, no file I/O, ~128MB memory). Any logic that requires a database call or external service should run at origin.
- **Low-traffic internal tools**: setting up CDN adds operational complexity. Internal dashboards, admin tools, and low-traffic B2B apps don't justify CDN overhead.
