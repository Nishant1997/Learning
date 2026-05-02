# Load Balancing

---

## 1. What It Is and the Problem It Solves

A load balancer distributes incoming traffic across multiple backend servers (a "pool" or "fleet"). Without it:
- A single server handles all traffic — it becomes the bottleneck and single point of failure.
- When traffic spikes, the server crashes or degrades for all users.
- Deploying a new version requires downtime.

**Load balancing provides:**
- **Horizontal scalability**: add more servers to handle more load.
- **High availability**: if one server fails, traffic is automatically routed to healthy servers.
- **Zero-downtime deployments**: drain one server at a time, deploy, re-add.
- **Traffic shaping**: canary deployments, A/B testing, blue-green deployments.

---

## 2. How It Works

### L4 vs L7 Load Balancing

The OSI model layer where the load balancer operates determines what it can see and act on.

```
L4 — Transport Layer (TCP/UDP)
┌─────────────────────────────────────────┐
│  Load balancer sees: IP + TCP port only  │
│  Does NOT inspect: HTTP headers, cookies │
│  Forwarding: NAT or TCP proxy            │
│  Performance: Extremely fast (kernel)    │
│  Examples: AWS NLB, haproxy L4, ipvs    │
└─────────────────────────────────────────┘

L7 — Application Layer (HTTP/HTTPS)
┌──────────────────────────────────────────────────────┐
│  Load balancer sees: full HTTP headers, URL, cookies  │
│  Can: route by path, header, cookie, body             │
│  Can: sticky sessions, SSL termination, auth          │
│  Can: rate limit, WAF, request rewriting              │
│  Performance: Slightly more CPU (parse HTTP)          │
│  Examples: AWS ALB, Nginx, HAProxy L7, Envoy          │
└──────────────────────────────────────────────────────┘
```

### Traffic Flow

```
Client
  │
  ▼
DNS → Load Balancer IP (VIP — Virtual IP)
  │
  ├──── Health Check: Server A ✓ (healthy)
  ├──── Health Check: Server B ✓ (healthy)
  └──── Health Check: Server C ✗ (unhealthy, excluded from pool)
  │
  ├─── Request 1 → Server A
  ├─── Request 2 → Server B
  └─── Request 3 → Server A
```

### Load Balancing Algorithms

#### Round Robin
```
Requests: 1   2   3   4   5   6
Servers:  A   B   C   A   B   C
```
Simple, fair for uniform request cost. Fails when requests have variable processing time.

#### Weighted Round Robin
```
Server A: weight 3  → gets 3/5 of traffic
Server B: weight 2  → gets 2/5 of traffic
(A, A, A, B, B, A, A, A, B, B, ...)
```
Use when servers have different hardware capacities.

#### Least Connections
```
Server A: 50 active connections
Server B: 20 active connections  ← next request goes here
Server C: 35 active connections
```
Optimal when some requests hold long connections (WebSockets, long HTTP polling). Avoids sending new requests to an already-busy server.

#### Least Response Time
```
Route to the server with the lowest (active_connections × avg_response_time).
Balances both load and latency.
```

#### IP Hash (Session Persistence)
```
hash(client_IP) mod N = Server index
```
Same client always hits the same server. Used for stateful applications (legacy session state). Problem: breaks if N changes (add/remove server) and doesn't distribute evenly under NAT.

#### Consistent Hashing
```
Map servers and client IDs onto a hash ring (0 to 2^32).
Client → nearest server clockwise on ring.
Adding/removing a server only remaps K/N keys (K=keys, N=servers) — minimal disruption.
Virtual nodes: each server has many points on ring for uniform distribution.
```
Used by: Cassandra, DynamoDB, CDN cache nodes. Covered in depth in `14-scalability-patterns/02-consistent-hashing.md`.

#### Random with Two Choices (Power of Two Choices)
```
Pick 2 random servers, route to the one with fewer connections.
Achieves near-optimal distribution with minimal coordination.
```
Used at Netflix (Ribbon), used in spread-load scenarios.

---

### Health Checks

```
Active health check:
  Load balancer probes each server every T seconds.
  If 3 consecutive failures → mark unhealthy → remove from pool.
  If 2 consecutive successes → mark healthy → add back.

  Types:
    TCP: can the server accept a connection?
    HTTP: does GET /health return 2xx?
    GRPC: does gRPC health check respond OK?
    Custom: check deep dependencies (DB reachable, cache warm)

Passive health check:
  Load balancer observes real traffic success/failure.
  If error rate for a server exceeds threshold → remove.
  Less intrusive but slower to detect failure.
```

### Connection Draining (Graceful Deregistration)

When a server is removed (deployment, scale-down):
1. Mark server as "draining" — stop sending new requests.
2. Wait for in-flight requests to complete (configurable timeout: 30–300s).
3. Then terminate the server.

```
AWS ALB: "Deregistration delay" = 300s default
Kubernetes: preStop hook + terminationGracePeriodSeconds
```

Never abruptly terminate servers — connections in flight get cut, causing errors for users.

---

### Sticky Sessions (Session Affinity)

```
Problem: user logs in on Server A (session stored in memory).
         Next request routed to Server B — user is logged out.

Solution 1: Use cookies
  Load balancer sets a cookie (e.g., AWSALB=xkj3n...).
  Subsequent requests with that cookie always go to Server A.

Solution 2: External session store
  Store session in Redis/database — any server can serve any user.
  (The correct long-term solution: sticky sessions are a band-aid)
```

---

### Architecture Tiers

```
Global Load Balancer (GeoDNS or Anycast)
    │
    ├── Region: us-east-1
    │       │
    │       └── Regional L7 LB (ALB)
    │               │
    │               ├── Server A
    │               ├── Server B
    │               └── Server C
    │
    └── Region: eu-west-1
            │
            └── Regional L7 LB (ALB)
                    └── Servers D, E, F
```

---

## 3. Available as a Service

| Service | Layer | Notes |
|---------|-------|-------|
| **AWS ALB** (Application LB) | L7 | Path/header routing, WebSocket, gRPC, WAF integration, Lambda targets |
| **AWS NLB** (Network LB) | L4 | Ultra-low latency, preserves client IP, static IPs/Elastic IPs, TCP/UDP/TLS |
| **AWS GLB** (Gateway LB) | L3 | For virtual appliances (firewalls, IDS) — transparent bump-in-wire |
| **Google Cloud Load Balancing** | L4/L7 | Global anycast L7 LB (single global IP, routes to nearest region) |
| **Azure Load Balancer** | L4 | Regional; Azure Application Gateway = L7 |
| **Nginx** | L4/L7 | OSS; `upstream` directive for pool; `least_conn`, `ip_hash`, weighted |
| **HAProxy** | L4/L7 | Battle-tested, sub-millisecond; used by GitHub, Reddit, Airbnb |
| **Envoy** | L7 | Cloud-native, xDS config API, gRPC-native, used as data plane in service meshes |
| **Traefik** | L7 | Kubernetes-native, automatic service discovery, Let's Encrypt integration |

---

## 4. How to Build From Scratch

### Minimal Round-Robin Load Balancer (Java)

```java
public class RoundRobinLoadBalancer {

    private final List<String> servers;
    private final AtomicInteger counter = new AtomicInteger(0);

    public RoundRobinLoadBalancer(List<String> servers) {
        this.servers = List.copyOf(servers);
    }

    public String next() {
        int index = counter.getAndIncrement() % servers.size();
        return servers.get(index);
    }
}
```

### Least Connections Load Balancer (Java)

```java
public class LeastConnectionsLoadBalancer {

    private final Map<String, AtomicInteger> connectionCount;

    public LeastConnectionsLoadBalancer(List<String> servers) {
        connectionCount = servers.stream()
            .collect(Collectors.toConcurrentMap(s -> s, s -> new AtomicInteger(0)));
    }

    public String acquire() {
        return connectionCount.entrySet().stream()
            .min(Comparator.comparingInt(e -> e.getValue().get()))
            .map(e -> {
                e.getValue().incrementAndGet();
                return e.getKey();
            })
            .orElseThrow();
    }

    public void release(String server) {
        connectionCount.get(server).decrementAndGet();
    }
}
```

### Health Check Loop (Java)

```java
@Component
public class HealthChecker {

    private final Set<String> healthyServers = ConcurrentHashMap.newKeySet();
    private final Map<String, Integer> failureCount = new ConcurrentHashMap<>();

    @Scheduled(fixedDelay = 5000)
    public void check() {
        List<String> allServers = configuredServers();
        allServers.forEach(server -> {
            boolean healthy = ping(server); // HTTP GET /health
            if (healthy) {
                failureCount.put(server, 0);
                healthyServers.add(server);
            } else {
                int failures = failureCount.merge(server, 1, Integer::sum);
                if (failures >= 3) healthyServers.remove(server); // 3-strike rule
            }
        });
    }
}
```

### Nginx Load Balancer Config

```nginx
upstream backend {
    least_conn;                     # Algorithm: least connections
    server 10.0.0.1:8080 weight=3;
    server 10.0.0.2:8080 weight=2;
    server 10.0.0.3:8080 backup;   # Only used when others are down

    keepalive 32;                   # Maintain 32 idle upstream connections
}

server {
    listen 80;
    location / {
        proxy_pass http://backend;
        proxy_next_upstream error timeout http_500;  # Retry on failure
        proxy_connect_timeout 1s;
        proxy_read_timeout 30s;
    }
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Thundering herd on recovery** | Server comes back as healthy; all in-flight requests sent to it simultaneously | Gradual ramp-up (canary weight 5% → 25% → 100%); warmup time |
| **Health check passes but server is degraded** | `/health` endpoint returns 200 but App hangs on DB queries | Deep health check: `/health/deep` checks DB, cache connectivity; set timeout |
| **Sticky session breaks on scale-out** | New server has no session context | Externalize session to Redis; avoid sticky sessions for stateless APIs |
| **IP Hash skewed distribution** | Corporate NAT: 10,000 users share one IP → all go to same server | Use cookie-based affinity or migrate to stateless JWT |
| **Asymmetric load with Round Robin** | Some requests take 10ms, some 10s — Round Robin distributes by count not cost | Switch to Least Connections or Least Response Time |
| **Load balancer SPOF** | Single load balancer instance fails — entire app down | Active-passive HA pair (keepalived + VIP failover); cloud-managed LBs are HA by default |
| **Slow client attacks** | Client sends headers slowly (Slowloris) — ties up LB connections | Timeout at first byte and between reads; limit connections per IP |
| **Connection draining not configured** | Server terminates immediately during deployment; in-flight requests dropped | Configure deregistration delay (ALB default 300s); set to match P99 request latency |

---

## 6. Interview Tradeoff Q&A

**Q: What is the difference between L4 and L7 load balancing and when would you use each?**
> L4 (transport): routes by IP+port, extreme throughput, preserves client IP natively, no protocol inspection. Use when: low latency is critical (gaming, IoT), you need UDP routing, you're dealing with non-HTTP protocols, or you need static IPs on the load balancer (AWS NLB supports Elastic IPs). L7 (application): understands HTTP — can route by URL path (`/api` → service A, `/static` → CDN), manipulate headers, do SSL termination, enforce auth, apply WAF rules. Use for all web/API traffic where intelligent routing, observability, and security matter. Most web systems use L7 at the edge and L4 optional internally.

**Q: How would you implement zero-downtime deployments?**
> Rolling deployment with connection draining: (1) Register new server version in pool at weight 0; (2) Increase weight gradually (canary: 5% → 25% → 100%); (3) Deregister old servers — LB drains existing connections, no new requests; (4) Old servers terminate after drain timeout. For ALB: use target group weights with blue-green groups. Monitor error rate and latency during rollout; auto-rollback if error rate exceeds threshold.

**Q: How does load balancing relate to consistent hashing?**
> Standard algorithms (round robin, least connections) don't consider cache affinity — request for `/user/42` might go to server A, then B, missing cache on B. Consistent hashing ensures the same key always routes to the same server, maximizing cache hits. Used for: distributed caches where you need to route cache reads to the same node that holds the data (Memcached with consistent hashing), session stores, and anywhere you need "same client → same server" without cookies. Downside: needs rebalancing when servers join/leave — virtual nodes minimize disruption.

**Q: What happens when your load balancer becomes the bottleneck?**
> A load balancer at 10 Gbps bandwidth or 1M connections/sec can become the bottleneck. Solutions: (1) Scale the LB itself (AWS ALB auto-scales behind the scenes; NLB is designed for extreme throughput); (2) Use DNS-level load balancing to distribute across multiple LBs; (3) Use anycast routing to spread traffic directly to regional pools; (4) Move to a distributed proxy model (service mesh sidecars) to eliminate the centralized bottleneck.

---

## 7. When NOT to Use These Patterns

- **Sticky sessions as a permanent solution**: it's a short-term fix. The real fix is externalizing session state so any server can serve any request. Sticky sessions prevent effective scaling and make deployments risky.
- **L7 load balancing for internal service mesh calls**: adds overhead for every inter-service call. Use a service mesh sidecar proxy (Envoy) with local load balancing instead.
- **Custom round-robin in application code**: application-level load balancing is fragile. Let the infrastructure (LB, service mesh, DNS SRV) handle it. Application code should know nothing about the server fleet.
- **Health check endpoint that checks nothing**: `GET /health → 200 OK` always, even when the database is down. Health checks must validate true operational readiness (DB reachable, critical dependencies available).
