# DNS — Domain Name System

---

## 1. What It Is and the Problem It Solves

DNS is the internet's distributed phone book. Humans use names (`api.example.com`); computers use IP addresses (`93.184.216.34`). DNS bridges that gap.

**Without DNS:**
- Every client would need a local file mapping every hostname to every IP.
- Changing a server IP would require updating every client in the world simultaneously.
- There is no way to route to the nearest server based on geography.

**DNS solves:**
- Human-readable names → machine-routable IPs.
- Decentralized updates — change the IP once at the authoritative source; clients pick it up as TTL expires.
- Geographic routing, failover, load distribution.

---

## 2. How It Works

### Resolution Flow (Recursive)

```
Client Browser
    │
    ▼
Recursive Resolver (ISP or 8.8.8.8 / 1.1.1.1)
    │  Cache miss
    ▼
Root Name Server  (13 clusters worldwide, hardcoded)
    │  "I don't know api.example.com; ask .com TLD"
    ▼
TLD Name Server (.com, .org, .io ...)
    │  "I don't know; ask ns1.example.com"
    ▼
Authoritative Name Server (ns1.example.com — your server)
    │  "api.example.com → 93.184.216.34, TTL 300"
    ▼
Recursive Resolver caches it until TTL expires
    │
    ▼
Client gets the IP, opens TCP connection
```

### DNS Record Types

| Record | Purpose | Example |
|--------|---------|---------|
| **A** | Hostname → IPv4 | `api.example.com → 1.2.3.4` |
| **AAAA** | Hostname → IPv6 | `api.example.com → 2001:db8::1` |
| **CNAME** | Alias → another hostname | `www → api.example.com` (can't be used on root/apex) |
| **MX** | Mail server with priority | `10 mail.example.com` |
| **NS** | Delegates zone to name server | `example.com NS ns1.example.com` |
| **TXT** | Free-form text, used for SPF/DKIM/DMARC | `v=spf1 include:_spf.google.com ~all` |
| **SRV** | Service location with port | `_http._tcp 10 0 8080 api.example.com` |
| **PTR** | Reverse DNS (IP → hostname) | `4.3.2.1.in-addr.arpa → api.example.com` |
| **SOA** | Start of authority — zone metadata | Serial, refresh, retry, expire, min TTL |
| **CAA** | Which CAs can issue certs for domain | `0 issue "letsencrypt.org"` |

### TTL (Time-To-Live)

- TTL is set **by you** on the authoritative server per record.
- Resolvers and clients respect TTL as a cache duration.
- **Low TTL (30–60s)**: fast failover, more DNS queries, more load on authoritative server.
- **High TTL (3600–86400s)**: fewer queries, slower propagation on IP change.
- **Best practice for migrations**: reduce TTL to 60s a day *before* the change; restore to 300+ after.

### Negative Caching

If a name doesn't exist (`NXDOMAIN`), resolvers cache that result too (duration = SOA min TTL). New records propagate slowly if resolvers have cached the negative response.

### Round-Robin DNS

Return multiple A records for the same hostname. The resolver returns them in different order to different clients — crude load balancing with no health awareness.

```
api.example.com  A  1.2.3.4
api.example.com  A  1.2.3.5
api.example.com  A  1.2.3.6
```

---

## 3. Available as a Managed Service

| Service | Notes |
|---------|-------|
| **AWS Route 53** | GeoDNS, latency-based routing, health checks, failover routing, Alias records (free queries for AWS resources), DNSSEC |
| **Google Cloud DNS** | 100% SLA, global anycast, DNSSEC, low-latency recursive resolver (8.8.8.8) |
| **Azure DNS** | Integrated with Azure, supports private DNS zones for VNet |
| **Cloudflare DNS** | Fastest public resolver (1.1.1.1), DDoS-protected authority, free tier, DNSSEC, private resolvers |
| **NS1** | Traffic management, filter chains for advanced routing logic |

### Managed Service Key Features to Know for Interviews

- **Route 53 Routing Policies**: Simple, Weighted, Latency-based, Geolocation, Geoproximity, Failover, Multi-value.
- **Health Checks** (Route 53, Cloudflare): automatically remove unhealthy endpoints from DNS responses.
- **Private DNS Zones**: resolve internal hostnames within a VPC/VNet without exposing to public internet.
- **Alias Record** (Route 53): like CNAME but can be used on root/apex domain; no extra query hop; free for AWS resources.

---

## 4. How to Build a Simple Authoritative DNS Server from Scratch

A DNS query is a UDP datagram (port 53). The protocol is defined in RFC 1035.

```
DNS Message Format:
┌─────────────────────────────┐
│  Header (12 bytes)          │  ID, QR, Opcode, AA, TC, RD, RA, RCODE, QDCOUNT, ANCOUNT...
├─────────────────────────────┤
│  Question Section           │  QNAME (encoded labels), QTYPE, QCLASS
├─────────────────────────────┤
│  Answer Section             │  NAME, TYPE, CLASS, TTL, RDLENGTH, RDATA
├─────────────────────────────┤
│  Authority Section          │  NS records if delegating
├─────────────────────────────┤
│  Additional Section         │  A records for NS hostnames (glue records)
└─────────────────────────────┘
```

### Minimal Java Pseudocode

```java
// Extremely simplified — real DNS needs full RFC 1035 encoding
DatagramSocket socket = new DatagramSocket(53);
Map<String, String> records = Map.of("api.example.com.", "93.184.216.34");

while (true) {
    byte[] buf = new byte[512];
    DatagramPacket request = new DatagramPacket(buf, buf.length);
    socket.receive(request);

    DnsMessage query = DnsMessage.parse(request.getData());
    String name = query.getQuestion().getName();
    String ip = records.getOrDefault(name, null);

    DnsMessage response = DnsMessage.buildResponse(query, ip); // set QR=1, AA=1
    byte[] responseBytes = response.encode();
    socket.send(new DatagramPacket(responseBytes, responseBytes.length,
                request.getAddress(), request.getPort()));
}
```

Real production DNS servers (BIND, PowerDNS, CoreDNS) implement:
- Full label compression (RFC 1035 §4.1.4).
- Zone transfer (AXFR/IXFR) between primary and secondary servers.
- DNSSEC (signing records with private key; clients verify with public key in parent zone).
- Rate limiting to prevent amplification attacks.
- EDNS0 extensions for responses larger than 512 bytes (up to 4096 bytes).

---

## 5. Edge Cases and Failure Modes

| Failure | Cause | Defense |
|---------|-------|---------|
| **DNS Amplification DDoS** | Attacker spoofs source IP; small query → large UDP response to victim | Response Rate Limiting (RRL), only respond to known ranges, use TCP for large responses |
| **DNS Cache Poisoning** | Attacker injects forged records into resolver cache (Kaminsky attack) | DNSSEC; source port randomization; 0x20 encoding |
| **TTL Propagation Delay** | Changed IP propagates slowly because resolvers cached old TTL | Reduce TTL 24h before any planned IP change |
| **NXDOMAIN Flooding** | Queries for non-existent names exhaust resolver CPU | Negative cache, NSEC/NSEC3 (authenticated denial of existence) |
| **Split-Horizon DNS** | Internal hosts should resolve to private IPs; external to public IPs | Separate authoritative zones per network (private DNS zone) |
| **CNAME on Apex** | RFC prohibits CNAME at zone apex (e.g., `example.com`) | Use ALIAS / ANAME records (Route 53 Alias, Cloudflare CNAME flattening) |
| **Long CNAME Chains** | `a → b → c → d → ...` adds latency | Flatten chains; clients typically limit to 8 hops |
| **DNS-based Failover Lag** | Client cached old IP; new health check passed but client keeps hammering dead server | Low TTL + application-level retry with exponential backoff |

---

## 6. Interview Tradeoff Q&A

**Q: What happens when you type `google.com` in the browser?**
> Browser checks its own DNS cache → OS cache (`/etc/hosts` then system resolver) → recursive resolver cache → iterative walk: root → .com TLD → google authoritative → A record returned → TCP 3-way handshake → TLS handshake → HTTP request. DNS is usually ~1–5ms on cache hit or ~40–200ms on full resolution.

**Q: How does Route 53 failover routing work?**
> You create a primary and a secondary record. Route 53 health-checks the primary endpoint. If it fails (configurable threshold: 3 consecutive failures over HTTP/TCP/HTTPS), Route 53 automatically returns the secondary record. Failover is bounded by TTL — clients holding old cached records still hit the dead endpoint until TTL expires. Use low TTL (30–60s) for critical failover scenarios.

**Q: Why can't you put a CNAME on your root domain?**
> RFC 1035 says a zone with a CNAME can have no other records for that name. But the apex must have NS and SOA records. Therefore CNAME at apex violates the spec. Cloudflare and Route 53 work around this with proprietary "CNAME flattening" / "Alias" records that behave like CNAME at query time but publish as A records.

**Q: What is DNSSEC and when would you use it?**
> DNSSEC adds a chain of cryptographic signatures from root → TLD → authoritative. Resolvers can verify that DNS responses have not been tampered with. Use it for high-value domains (finance, healthcare, government). Adds ~10–20% overhead to DNS responses. Not a substitute for HTTPS — only validates DNS integrity, not the server identity.

**Q: Difference between GeoDNS and anycast?**
> GeoDNS routes based on the resolver's IP geo-location — different DNS answers for users in different regions. Anycast routes at the IP level — the same IP address is advertised from multiple PoPs; BGP routes the client's request to the topologically nearest one. Anycast is used for DNS resolver infrastructure itself (e.g., Cloudflare's 1.1.1.1 is an anycast address). They can be combined: anycast to reach the nearest GeoDNS infrastructure.

---

## 7. When NOT to Use These Patterns

- **Round-robin DNS as load balancer**: no health awareness, clients cache records, sticky for TTL duration. Use a real load balancer with health checks instead.
- **Very short TTL globally**: increases authoritative server load and query costs (Route 53 charges per query). Only use short TTL during planned migrations, not permanently.
- **DNS for service discovery inside a cluster**: too slow for fine-grained microservice routing. Use a proper service registry (Consul, Kubernetes DNS with low TTL) or a service mesh instead.
