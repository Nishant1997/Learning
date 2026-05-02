# TCP, UDP, and HTTP (1.1 / 2 / 3)

---

## 1. What It Is and the Problem It Solves

The internet's communication stack layers reliability, ordering, and presentation on top of raw packet routing.

- **TCP** — reliable, ordered, connection-oriented byte stream. The foundation of HTTP, databases, SSH.
- **UDP** — unreliable, unordered, connectionless datagrams. The foundation of DNS, video streaming, gaming, QUIC.
- **HTTP** — the application-layer protocol that browsers and APIs speak on top of TCP (or QUIC for HTTP/3).

Understanding these matters because every architectural decision — which protocol to use for inter-service calls, why HTTP/2 improves gRPC, why WebRTC uses UDP — flows from knowing these fundamentals.

---

## 2. How It Works

### TCP — Three-Way Handshake

```
Client                        Server
  │──── SYN (seq=x) ──────────▶│   Client: "I want to connect, starting at seq x"
  │◀─── SYN-ACK (seq=y,ack=x+1)│   Server: "OK, my seq is y, I got your x"
  │──── ACK (ack=y+1) ─────────▶│   Client: "Got your y"
  │                             │
  │═══════ DATA TRANSFER ═══════│
  │                             │
  │──── FIN ────────────────────▶│   Four-way teardown (FIN, FIN-ACK, FIN, ACK)
```

**What TCP guarantees:**
- **Ordered delivery**: sequence numbers ensure bytes arrive in order.
- **Reliable delivery**: ACKs + retransmission on timeout.
- **Flow control**: receiver advertises a window size; sender doesn't overwhelm it.
- **Congestion control**: slow start, congestion avoidance, fast retransmit (cubic/BBR algorithms).

**TCP Cost:**
- 1.5 RTT minimum to establish connection before first byte of data.
- Head-of-line blocking: if one packet is lost, all subsequent packets wait for retransmission.
- Kernel state per connection: file descriptors, memory buffers.

### UDP — Datagram Model

```
Client                        Server
  │──── Datagram ──────────────▶│  Fire and forget. No handshake. No ACK.
  │──── Datagram ──────────────▶│  Datagrams may arrive out of order or not at all.
```

**What UDP provides:**
- Low latency — no handshake, no retransmission delays.
- No ordering guarantee — application must handle if needed.
- No reliability — application must handle if needed.

**When UDP wins:**
- Real-time audio/video where a late packet is worse than a dropped one.
- DNS queries (short, answer fits in one datagram, app retries on timeout).
- Online games (position updates — latest state made stale by an old retransmitted one).
- QUIC (which adds reliability and ordering on top of UDP, in userspace).

---

### HTTP/1.1

Released 1997. Dominant until ~2015.

```
Client                        Server
  │──── TCP connect ────────────▶│
  │──── GET /api/users ─────────▶│
  │◀─── 200 OK + body ───────────│
  │──── GET /api/profile ────────▶│  (next request must wait for previous response)
  │◀─── 200 OK + body ───────────│
```

**Problems:**
- Head-of-line blocking at HTTP layer — one slow response blocks the next.
- Connection overhead — browsers open 6 parallel connections per host as a workaround.
- Headers are plain text and repeated on every request (cookies, User-Agent sent every time).
- **Keep-Alive**: `Connection: keep-alive` reuses TCP connection but still one request/response at a time.

---

### HTTP/2

Released 2015 (RFC 7540). Uses binary framing over TLS.

```
Single TCP Connection
┌────────────────────────────────────────────────────┐
│  Stream 1: GET /api/users     ──▶  response frames  │
│  Stream 3: GET /api/profile   ──▶  response frames  │  ← Multiplexed: all on same TCP
│  Stream 5: GET /static/app.js ──▶  response frames  │
└────────────────────────────────────────────────────┘
```

**Improvements over HTTP/1.1:**
- **Multiplexing**: multiple requests/responses in flight over one TCP connection, interleaved as frames.
- **Header compression (HPACK)**: headers encoded in a shared header table, dramatically reducing size.
- **Server push**: server can proactively send resources the client will need before it asks.
- **Stream prioritization**: client can signal which responses matter more.

**Remaining problem:**
- TCP head-of-line blocking still exists at transport layer. If one TCP packet is lost, all HTTP/2 streams stall regardless of stream independence.

---

### HTTP/3 (QUIC)

Released 2022 (RFC 9114). Built on **QUIC** which runs over **UDP**.

```
Client                         Server
  │──── QUIC CRYPTO (1-RTT) ───▶│  Combined transport + TLS handshake (1 RTT vs 2 for TCP+TLS)
  │◀─── CRYPTO ACK + key ────────│
  │══ QUIC Stream 0: GET /users ▶│
  │══ QUIC Stream 2: GET /img   ▶│  ← True stream independence: lost packet only blocks one stream
  │◀═ Stream 0: 200 OK ══════════│
  │◀═ Stream 2: 200 OK ══════════│
```

**Improvements:**
- **0-RTT reconnects**: if client has previous session token, can send data in first packet.
- **No TCP HOL blocking**: QUIC streams are independent; packet loss only affects the stream it belongs to.
- **Connection migration**: QUIC connections survive IP changes (e.g., switching from WiFi to LTE) via connection IDs, unlike TCP which is tied to IP:port 4-tuple.
- **Built-in TLS 1.3**: encryption is mandatory, not optional.

**Trade-offs:**
- UDP may be throttled by enterprise firewalls and middle-boxes.
- CPU overhead: TLS + congestion control in userspace vs kernel-optimized TCP.
- Debugging is harder (encrypted, no tcpdump-friendly hex).

---

### Protocol Comparison at a Glance

| Feature | HTTP/1.1 | HTTP/2 | HTTP/3 (QUIC) |
|---------|----------|--------|----------------|
| Transport | TCP | TCP | UDP (QUIC) |
| Multiplexing | No (workaround: 6 conns) | Yes (streams, 1 TCP conn) | Yes (independent streams) |
| HOL Blocking | HTTP layer | TCP layer | None |
| Header compression | None | HPACK | QPACK |
| Handshake cost | TCP (1.5 RTT) + TLS (1 RTT) = 2.5 RTT | Same | 1 RTT (0-RTT reconnect) |
| Connection migration | No | No | Yes |
| Encryption | Optional | Required (browsers) | Mandatory |

---

## 3. Available as a Managed Service

| Service | Notes |
|---------|-------|
| **AWS ALB** | HTTP/2 to clients; HTTP/1.1 or HTTP/2 to targets |
| **AWS CloudFront** | HTTP/3 + QUIC support (2022+) |
| **Google Cloud Load Balancing** | HTTP/2, QUIC/HTTP/3 at edge |
| **Cloudflare** | HTTP/3 widely supported at edge; HTTP/2 to origin |
| **Nginx / Envoy** | OSS: full HTTP/2 multiplexing, partial HTTP/3 support (`--with-http_v3_module`) |
| **Wireshark / tcpdump** | Debugging tools — examine TCP streams, QUIC requires special dissectors |

---

## 4. How to Build Understanding from Scratch

### Minimal TCP Echo Server (Java)

```java
import java.net.*;
import java.io.*;

public class TcpEchoServer {
    public static void main(String[] args) throws IOException {
        ServerSocket server = new ServerSocket(8080);
        System.out.println("Listening on 8080");

        while (true) {
            Socket client = server.accept();                 // Blocks — OS completes 3-way handshake
            new Thread(() -> {
                try (var r = new BufferedReader(new InputStreamReader(client.getInputStream()));
                     var w = new PrintWriter(client.getOutputStream(), true)) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        w.println("ECHO: " + line);          // Echo back
                    }
                } catch (IOException e) { /* client disconnected */ }
            }).start();
        }
    }
}
```

### Minimal UDP Echo Server (Java)

```java
DatagramSocket socket = new DatagramSocket(9090);
byte[] buf = new byte[1024];
while (true) {
    DatagramPacket pkt = new DatagramPacket(buf, buf.length);
    socket.receive(pkt);                                    // Blocks
    // Echo back to sender — no connection state
    socket.send(new DatagramPacket(pkt.getData(), pkt.getLength(),
                                   pkt.getAddress(), pkt.getPort()));
}
```

### Observing HTTP/2 Multiplexing (curl)

```bash
# Force HTTP/2 and show stream IDs:
curl -v --http2 https://api.example.com/users &
curl -v --http2 https://api.example.com/profile &
# Both requests use the same TCP connection (observe stream IDs 1, 3 in headers)
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **TCP SYN flood** | Attacker sends many SYNs without completing handshake, exhausting server half-open connection table | SYN cookies: encode connection state in the initial sequence number so server holds no state until ACK |
| **TIME_WAIT exhaustion** | After connection close, socket stays in TIME_WAIT (2×MSL = 60–120s), limiting new connections from same src port | `SO_REUSEPORT`, increase local port range, tune `tcp_tw_reuse` |
| **Nagle's algorithm** | Buffers small writes to fill a segment — adds latency to interactive protocols | `TCP_NODELAY` socket option (used by Redis, PostgreSQL replication) |
| **HTTP/2 flow control wrong** | If initial window size too small, streams stall waiting for WINDOW_UPDATE | Tune `http2_init_window_size` in Nginx; monitor stalled streams in profiler |
| **UDP firewall blocking** | Corporate firewalls block UDP 443 (needed for QUIC/HTTP/3) | Graceful fallback to TCP HTTP/2; browser detects QUIC support via Alt-Svc header |
| **Head-of-line blocking misconception** | Engineers believe HTTP/2 fully solves HOL blocking, but TCP HOL remains | For high-loss networks (mobile) HTTP/3 over QUIC is significantly better |
| **CLOSE_WAIT buildup** | Server holds connections in CLOSE_WAIT if application doesn't close after client FIN | Properly close sockets in finally blocks; monitor with `ss -s` |

---

## 6. Interview Tradeoff Q&A

**Q: Why does HTTP/2 still have head-of-line blocking?**
> HTTP/2 eliminates HOL blocking at the HTTP layer (multiple requests multiplexed over one connection). But they all share a single TCP connection. If one TCP packet is dropped, TCP's in-order delivery means *all* HTTP/2 streams wait for retransmission. HTTP/3 runs streams over QUIC which has independent stream flow control even inside one "connection" — a lost UDP packet only blocks the stream it belongs to.

**Q: When would you choose UDP over TCP for a backend service?**
> UDP when: (1) latest data is more valuable than old retransmitted data — video frames, game positions; (2) request-response fits in a single datagram and the app handles timeout/retry — DNS; (3) you need multicast/broadcast — UDP supports it, TCP doesn't; (4) you're building QUIC-like transport and want full control. For reliability-sensitive data (payments, orders, configs), always TCP.

**Q: What is the cost of a TCP connection and when does it matter?**
> A TCP handshake costs 1.5 RTT before the first byte of useful data. TLS 1.2 adds another 2 RTT; TLS 1.3 adds 1 RTT; TLS 1.3 0-RTT resumption adds 0 RTT. For APIs called thousands of times per second, connection pooling is mandatory. For microservices with short-lived connections, the overhead compounds. This is why gRPC (HTTP/2) uses long-lived multiplexed streams, not a new TCP connection per RPC.

**Q: What is HTTP Keep-Alive and how does connection pooling help?**
> `Connection: keep-alive` tells the server not to close the TCP connection after responding. The client reuses it for the next request. Connection pools (e.g., HikariCP for JDBC, Apache HttpClient) maintain a set of established connections ready to send requests, eliminating per-request TCP + TLS handshake overhead. In high-throughput services, disabling keep-alive can multiply latency and CPU overhead by 5x.

**Q: HTTP/3 uses UDP — doesn't that lose reliability?**
> QUIC (which HTTP/3 is built on) implements reliability, ordering, and congestion control *inside* QUIC, at the application layer, over UDP. It's not "raw UDP". The advantage: QUIC can be updated and deployed without kernel upgrades (unlike TCP), and it eliminates TCP's HOL blocking at the stream level.

---

## 7. When NOT to Use These

- **HTTP/2 for internal microservices with short-lived connections**: the multiplexing benefit is minimal when services communicate via a service mesh that already manages connection pools. HTTP/1.1 with connection pooling works fine for most internal RPC.
- **QUIC/HTTP/3 for internal data-center traffic**: runs over UDP which is often deprioritized inside data centers. Network path is reliable; the complexity isn't worth it. Use HTTP/2 + gRPC internally.
- **TCP for latency-critical real-time telemetry at high frequency**: sensors sending location updates 30 times/sec benefit from UDP — a dropped or late position update is irrelevant; the next one arrives 33ms later.
