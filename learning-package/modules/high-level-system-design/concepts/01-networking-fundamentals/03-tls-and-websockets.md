# TLS, WebSockets, and Real-Time Protocols

---

## 1. What It Is and the Problem It Solves

### TLS (Transport Layer Security)
Raw TCP carries data in plaintext. Any router between client and server can read or modify it (man-in-the-middle). TLS adds:
- **Confidentiality**: traffic is encrypted.
- **Integrity**: any tampering is detected (MAC/AEAD).
- **Authentication**: server proves its identity via a certificate signed by a trusted CA.

TLS is what makes HTTP → HTTPS, TCP → TLS+TCP. It is the bedrock of secure internet communication.

### WebSockets
HTTP is request-response: the client always initiates. WebSockets solve the **server-push problem**: after an initial HTTP upgrade handshake, the connection becomes a full-duplex persistent channel — both sides can send at any time, with low overhead.

### Server-Sent Events (SSE)
One-way server-to-client streaming over regular HTTP. Simpler than WebSocket where the client only needs to receive.

### Long Polling
A workaround before WebSockets: client sends a request; server holds it open until data is ready, then responds. The client immediately re-requests. More of a pattern than a protocol.

---

## 2. How It Works

### TLS 1.3 Handshake (Modern)

```
Client                               Server
  │──── ClientHello ────────────────▶│  Supported cipher suites, TLS version,
  │     (+ key_share for ECDHE)      │  client random, supported extensions
  │                                  │
  │◀─── ServerHello ─────────────────│  Chosen cipher, server random, key_share
  │◀─── Certificate ─────────────────│  Server's cert chain (domain → intermediate → root CA)
  │◀─── CertificateVerify ───────────│  Signature proving server owns private key
  │◀─── Finished ────────────────────│  Handshake hash encrypted with derived key
  │                                  │  ← At this point keys are derived from ECDHE
  │──── Finished ────────────────────▶│  1 RTT total for initial handshake
  │                                  │
  │══════════ Application Data ══════│  Encrypted from first byte
```

**TLS 1.3 vs 1.2 key differences:**
- TLS 1.2: 2 RTT handshake. TLS 1.3: 1 RTT. 0-RTT resumption possible (with replay attack risk).
- TLS 1.3 removed weak cipher suites (RC4, 3DES, SHA-1 in signatures, RSA key exchange).
- All TLS 1.3 cipher suites provide Perfect Forward Secrecy (ephemeral key exchange — past sessions stay safe even if server private key is later compromised).

### Certificate Chain

```
Root CA (Mozilla/OS trust store)
    └── Intermediate CA (signed by Root)
            └── Server Certificate (signed by Intermediate)
                    Domain: *.example.com
                    Valid: 2025-01-01 to 2026-01-01
                    Public Key: (RSA 2048 or ECDSA P-256)
                    SANs: api.example.com, www.example.com
```

Browsers ship with ~100–150 trusted root CAs. A certificate is valid only if the chain leads to a trusted root within the validity period.

**Certificate Revocation:**
- **CRL** (Certificate Revocation List): huge file, slow to download.
- **OCSP** (Online Certificate Status Protocol): real-time but adds latency.
- **OCSP Stapling**: server fetches its own OCSP response and staples it to the TLS handshake — client doesn't need a separate round trip.

---

### Mutual TLS (mTLS)

```
Standard TLS: only the CLIENT verifies the SERVER's certificate.
mTLS:         BOTH sides present and verify certificates.

Client                               Server
  │──── ClientHello ────────────────▶│
  │◀─── ServerHello + Certificate ───│  Server authenticates to client
  │◀─── CertificateRequest ──────────│  Server asks client for its cert
  │──── Certificate (client cert) ──▶│  Client authenticates to server
  │──── CertificateVerify ──────────▶│
  │──── Finished ────────────────────▶│
```

Used for:
- Service-to-service auth in zero-trust networks (Istio injects client certs automatically).
- API clients with machine identities instead of API keys.
- Internal microservice calls where you want cryptographic identity, not just a shared secret.

---

### WebSocket Protocol

```
Client                               Server
  │──── HTTP GET /ws ───────────────▶│  Standard HTTP/1.1
  │     Upgrade: websocket           │
  │     Connection: Upgrade          │
  │     Sec-WebSocket-Key: ...       │
  │                                  │
  │◀─── 101 Switching Protocols ─────│  HTTP/1.1 101
  │     Upgrade: websocket           │
  │     Sec-WebSocket-Accept: ...    │
  │                                  │
  │◀════ TEXT/BINARY FRAMES ═════════│  Full duplex — either side sends any time
  │════▶ TEXT/BINARY FRAMES ═════════│
  │◀════ PING / PONG (keepalive) ════│
  │════▶ CLOSE frame ════════════════│  Graceful close
```

**WebSocket frames are compact:**
- 2–10 byte overhead per frame vs HTTP headers (hundreds of bytes per message in polling).
- Text frames for JSON/text; binary frames for protobuf/raw bytes.
- Built-in ping/pong for keepalive (prevents idle connection timeout by load balancers).

**WebSocket vs Polling Tradeoffs:**

| Approach | Latency | Server Load | Complexity |
|----------|---------|-------------|------------|
| Short polling (every 1s) | 0–1s | High — constant requests | Low |
| Long polling | Near real-time | Medium — fewer requests | Medium |
| SSE | Near real-time | Low | Low (one-way only) |
| WebSocket | Real-time | Low | Medium–High |

---

### Server-Sent Events (SSE)

```
Client                               Server
  │──── GET /events ────────────────▶│  Content-Type: text/event-stream
  │◀═══════════════════════════════  │  data: {"type":"price","value":42}\n\n
  │◀═══════════════════════════════  │  data: {"type":"price","value":43}\n\n
  │     (client can't send data)     │  Client can only receive
```

- Naturally uses HTTP/2 multiplexing — many SSE streams over one connection.
- Auto-reconnect built into browser `EventSource` API.
- Only server-to-client. Use WebSocket if client needs to send too.

---

## 3. Available as a Managed Service

| Service | Notes |
|---------|-------|
| **AWS ACM** (Certificate Manager) | Free TLS certs, auto-renewal, integrated with ALB/CloudFront/API Gateway |
| **Let's Encrypt** | Free, 90-day certs, automated via ACME protocol (Certbot, cert-manager in k8s) |
| **AWS API Gateway** | WebSocket API type; manages persistent connections at scale; routes messages to Lambda/backend |
| **AWS IoT Core** | MQTT over WebSocket (TLS); device-scale WebSocket management |
| **Ably / Pusher / Centrifugo** | Managed WebSocket infrastructure; scales to millions of concurrent connections |
| **Cloudflare** | TLS termination at edge; WebSocket proxying; TLS 1.3 by default; free cert issuance |
| **Nginx/Envoy** | Proxy layer for TLS termination and WebSocket upgrade forwarding |

---

## 4. How to Build From Scratch

### TLS Termination Architecture — Recommended Pattern

Never terminate TLS in application code. Terminate at the edge (load balancer, API gateway, sidecar proxy). Backends communicate over mTLS or plaintext within the trusted network.

```
Internet → [ALB / Nginx — TLS termination] → [Internal service — plaintext or mTLS]
```

### WebSocket Server in Java (using raw Java NIO is complex — show with a real library)

```java
// Spring Boot WebSocket handler
@Component
public class PriceUpdateHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);  // Register connection
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);  // Unregister
    }

    // Called by your event loop to push to all clients
    public void broadcast(String message) {
        sessions.removeIf(session -> {
            if (!session.isOpen()) return true;
            try {
                session.sendMessage(new TextMessage(message));
                return false;
            } catch (IOException e) {
                return true;  // Remove broken sessions
            }
        });
    }
}
```

### TLS Certificate Validation (Java — manual, for learning purposes)

```java
// Production: let your TLS library handle this. Never roll your own.
// Conceptually, the JVM validates:
// 1. Cert chain leads to a trusted root in the JVM truststore (cacerts)
// 2. Cert is not expired (NotBefore / NotAfter)
// 3. Domain matches SAN or CN (* wildcards allowed for one label)
// 4. Cert not revoked (via OCSP if OCSP checking is enabled)
// 5. Signature over cert is valid using parent's public key

SSLContext ctx = SSLContext.getInstance("TLSv1.3");
ctx.init(null, null, null);  // Uses JVM default truststore
HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
conn.setSSLSocketFactory(ctx.getSocketFactory());
```

### WebSocket Scale-Out — Sticky Sessions Problem

WebSocket connections are persistent and stateful. If you scale out WebSocket servers, a user connected to server A can't receive messages published to server B.

```
Solution: Shared pub/sub backend

Client 1 ─── WebSocket ─── Server A ──╮
                                       ├── Redis Pub/Sub or Kafka Topic
Client 2 ─── WebSocket ─── Server B ──╯
                                       When server B publishes, server A receives
                                       it from Redis and pushes to its connected clients
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Certificate expiry** | Cert expires; all clients reject connection | Auto-renewal (ACM, Let's Encrypt via cert-manager); alert at 30-day and 7-day remaining |
| **Mixed content** | HTTPS page loads HTTP resource; browsers block it | Content-Security-Policy, HSTS, audit all resource URLs |
| **WebSocket timeout** | Idle WebSocket closed by load balancer (default idle timeout 60s on ALB) | Send periodic ping frames; increase ALB idle timeout for WebSocket targets |
| **TLS 1.0/1.1 in prod** | Old TLS versions have known vulnerabilities (POODLE, BEAST) | Enforce minimum TLS 1.2; prefer 1.3; use `ssl_protocols TLSv1.2 TLSv1.3` in Nginx |
| **Certificate pinning issues** | App pins cert SHA-256; cert rotated; app can't connect | Pin public key hash (more stable than cert hash); support multiple pin versions during rotation |
| **WebSocket thundering herd** | All clients reconnect simultaneously after server restart | Random jitter on client reconnect (exponential backoff: `delay = min(base * 2^attempt + rand, maxDelay)`) |
| **Downgrade attack (FREAK/LOGJAM)** | Attacker forces weak cipher negotiation | Modern TLS 1.3 removed weak ciphers entirely; TLS 1.2 needs explicit cipher allowlist |
| **mTLS cert rotation** | Client cert expires; service-to-service calls fail | Short-lived certs (24h) auto-rotated by service mesh (Istio via SPIFFE/SPIRE) |
| **SSE reconnect storms** | Server restarts; thousands of clients reconnect at once | Stagger last-event-id based reconnect; rate-limit reconnect attempts at gateway |

---

## 6. Interview Tradeoff Q&A

**Q: What is Perfect Forward Secrecy and why does it matter?**
> With RSA key exchange (pre-TLS 1.3), the session key is encrypted with the server's long-lived RSA private key. If an attacker records encrypted traffic today and later obtains the private key, they can decrypt everything retroactively. PFS uses ephemeral Diffie-Hellman key exchange (ECDHE). The session key is derived from a temporary key that is discarded after the session. Even if the server's long-term private key is compromised later, past sessions cannot be decrypted. Every TLS 1.3 cipher suite mandates PFS. Choose `ECDHE_RSA` or `ECDHE_ECDSA` cipher suites in TLS 1.2.

**Q: How would you design a real-time notification system — SSE or WebSocket?**
> If only the server pushes notifications to the client (like price tickers, news feeds, system alerts): SSE. It's HTTP-native, works through HTTP/2 multiplexing, reconnects automatically, and requires no special infrastructure. If the client also needs to send messages back (like a chat app, collaborative editor, live game): WebSocket. The key architectural concern for WebSockets at scale is the connection affinity problem — solved via a shared pub/sub backend (Redis Streams, Kafka) so any backend server can reach any connected client.

**Q: What is HSTS and how does it prevent downgrade attacks?**
> `Strict-Transport-Security: max-age=31536000; includeSubDomains; preload` tells browsers to *always* use HTTPS for this domain, even if the user types `http://`. The browser refuses to send the plaintext HTTP request; it upgrades automatically. `preload` means the domain can be submitted to the Chrome/Firefox preload list, so the browser enforces HTTPS before the first visit (preventing the initial HTTP request that could be intercepted). Without HSTS, an attacker on the network can intercept the first HTTP request and strip TLS (SSLstrip attack).

**Q: How do you handle 1 million concurrent WebSocket connections?**
> Each WebSocket = one OS file descriptor + ~10–50KB of kernel buffer. At 1M connections: 1M FDs (increase `ulimit -n`), ~50GB RAM just for kernel buffers. Solutions: (1) Use a high-performance event-loop server (Netty, Vert.x, Node.js) — they handle thousands of connections per thread with non-blocking I/O vs one-thread-per-connection. (2) Scale horizontally with shared pub/sub. (3) Use managed service (Ably, AWS IoT Core) for very large connection counts. (4) Consider SSE if push-only — lighter than WebSocket.

---

## 7. When NOT to Use These

- **WebSockets for simple notifications where client never sends back**: SSE is simpler, requires no special proxy configuration, and is natively multiplexed over HTTP/2.
- **mTLS for every internal service when a service mesh is not in place**: operationally complex without automation. Start with network-level controls + API keys; adopt mTLS via Istio/Linkerd when you have the platform maturity.
- **TLS offloaded to application code**: TLS is CPU-intensive and requires careful implementation. Always terminate at a dedicated proxy (Nginx, Envoy, load balancer) which uses optimized crypto libraries (OpenSSL/BoringSSL backed by hardware AES acceleration).
- **Long polling in green-field systems**: it's a legacy workaround. WebSocket or SSE are always better for real-time requirements today.
