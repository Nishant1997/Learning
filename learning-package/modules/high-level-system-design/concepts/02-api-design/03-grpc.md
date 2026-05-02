# gRPC

---

## 1. What It Is and the Problem It Solves

gRPC (Google Remote Procedure Call) is a high-performance, contract-first RPC framework built on HTTP/2 and Protocol Buffers (Protobuf). Open-sourced by Google in 2015.

**Problems it solves over REST:**
- **Serialization cost**: JSON is text-based; parsing is CPU-intensive and produces larger payloads. Protobuf is a compact binary format — typically 3–10x smaller than JSON for the same data.
- **Schema drift**: REST APIs often have no enforced schema; clients and servers can go out of sync. gRPC's `.proto` file is the contract — compile-time enforcement in every language.
- **Client generation**: REST clients must be hand-written or generated from OpenAPI. gRPC generates typed clients in 10+ languages from the same `.proto` file.
- **Streaming**: REST is request-response. gRPC has 4 interaction patterns including server-streaming and bidirectional streaming over a single HTTP/2 connection.

**Where gRPC dominates:**
- Internal microservice-to-microservice communication at high throughput.
- Mobile clients that need low bandwidth (binary protocol).
- Real-time streaming (live metrics, data pipelines).

---

## 2. How It Works

### Protocol Buffers (Protobuf)

```protobuf
// user.proto
syntax = "proto3";
package user.v1;

option java_package = "com.example.user.v1";
option java_multiple_files = true;

service UserService {
  rpc GetUser (GetUserRequest) returns (User);
  rpc ListUsers (ListUsersRequest) returns (stream User);      // Server streaming
  rpc CreateUser (CreateUserRequest) returns (User);
  rpc BatchGetUsers (stream GetUserRequest) returns (stream User); // Bidirectional
}

message GetUserRequest {
  string user_id = 1;   // Field number 1 — binary key in encoding
}

message User {
  string id = 1;
  string name = 2;
  string email = 3;
  int64 created_at_millis = 4;
  repeated string roles = 5;    // repeated = array
  Address address = 6;          // Nested message
}

message Address {
  string street = 1;
  string city = 2;
  string country_code = 3;
}
```

**Protobuf binary encoding**:
- Fields identified by number (not name) → no schema in the wire format.
- Variable-length integers (varint) — small numbers encoded in 1–2 bytes.
- Zero-copy deserialization in some languages.
- Result: `User{id:"42", name:"Alice"}` takes ~15 bytes in Protobuf vs ~40 bytes in JSON.

### The 4 Communication Patterns

```
1. Unary (request-response, like REST)
   Client ──── GetUser(req) ────▶ Server
   Client ◀─── User(resp) ──────  Server

2. Server Streaming (server pushes multiple responses)
   Client ──── ListUsers(req) ───▶ Server
   Client ◀─── User(1) ──────────  Server
   Client ◀─── User(2) ──────────  Server
   Client ◀─── User(N) ──────────  Server
   Client ◀─── EOF ──────────────  Server
   Use: live market data, log tailing, large result sets

3. Client Streaming (client sends multiple messages)
   Client ──── Chunk(1) ─────────▶ Server
   Client ──── Chunk(2) ─────────▶ Server
   Client ──── EOF ──────────────▶ Server
   Client ◀─── UploadResult ──────  Server
   Use: file upload, bulk import

4. Bidirectional Streaming
   Client ◀═══════════════════════▶ Server
   Full duplex — both send any time
   Use: chat, live collaboration, telemetry
```

### HTTP/2 Foundation

gRPC runs over HTTP/2:
- Each RPC = one HTTP/2 stream on a shared TCP connection.
- Multiple concurrent RPCs over one connection (multiplexing).
- Binary framing — Protobuf frames wrapped in HTTP/2 DATA frames.
- Header compression (HPACK) — gRPC metadata (auth tokens, trace IDs) compressed.

### Status Codes

gRPC has its own status codes (different from HTTP):

| Code | Meaning |
|------|---------|
| `OK` (0) | Success |
| `CANCELLED` (1) | Client cancelled |
| `UNKNOWN` (2) | Unexpected error |
| `INVALID_ARGUMENT` (3) | Client sent bad data |
| `NOT_FOUND` (5) | Resource not found |
| `ALREADY_EXISTS` (6) | Duplicate |
| `PERMISSION_DENIED` (7) | Authorized but not permitted |
| `UNAUTHENTICATED` (16) | Not authenticated |
| `RESOURCE_EXHAUSTED` (8) | Rate limit / quota exceeded |
| `UNAVAILABLE` (14) | Server not ready, retry |
| `DEADLINE_EXCEEDED` (4) | Timeout |

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **gRPC (grpc.io)** | Core library — Java, Go, Python, C++, Kotlin, Node, Ruby, etc. |
| **Buf.build** | Schema registry for Protobuf; breaking change detection; linting; BSR (Buf Schema Registry) replaces scattered `.proto` files |
| **grpc-gateway** | Translates REST/JSON → gRPC (Go); expose REST API backed by gRPC service |
| **Envoy Proxy** | L7 proxy with native gRPC support: load balancing, retries, circuit breaking, gRPC-JSON transcoding |
| **AWS ALB** | gRPC target type support (2020+) — health checks on gRPC, sticky sessions |
| **gRPC-Web** | Browser-compatible subset of gRPC (browsers can't use HTTP/2 raw frames) — requires a proxy (Envoy) |
| **Connect (Buf)** | Modern gRPC-compatible protocol: same `.proto`, but works natively in browsers, curl, REST clients |

---

## 4. How to Build From Scratch

### Step 1: Define the proto file

```protobuf
// src/main/proto/order/v1/order.proto
syntax = "proto3";
package order.v1;
option java_package = "com.example.order.v1";

service OrderService {
  rpc GetOrder (GetOrderRequest) returns (Order);
  rpc CreateOrder (CreateOrderRequest) returns (Order);
  rpc StreamOrderUpdates (GetOrderRequest) returns (stream OrderUpdate);
}

message GetOrderRequest { string order_id = 1; }
message CreateOrderRequest {
  string user_id = 1;
  repeated OrderItem items = 2;
}
message OrderItem {
  string product_id = 1;
  int32 quantity = 2;
}
message Order {
  string id = 1;
  string user_id = 2;
  repeated OrderItem items = 3;
  string status = 4;
}
message OrderUpdate {
  string order_id = 1;
  string new_status = 2;
  int64 timestamp_millis = 3;
}
```

### Step 2: Maven build plugin (Java)

```xml
<!-- pom.xml -->
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-stub</artifactId>
    <version>1.63.0</version>
</dependency>
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-protobuf</artifactId>
    <version>1.63.0</version>
</dependency>
<plugin>
    <groupId>org.xolstice.maven.plugins</groupId>
    <artifactId>protobuf-maven-plugin</artifactId>
    <!-- Generates Java classes from .proto on mvn compile -->
</plugin>
```

### Step 3: Implement the service (Spring Boot gRPC server)

```java
@GrpcService
public class OrderServiceImpl extends OrderServiceGrpc.OrderServiceImplBase {

    private final OrderRepository orderRepo;

    @Override
    public void getOrder(GetOrderRequest request, StreamObserver<Order> responseObserver) {
        com.example.domain.Order order = orderRepo.findById(request.getOrderId())
            .orElseThrow(() -> Status.NOT_FOUND
                .withDescription("Order not found: " + request.getOrderId())
                .asRuntimeException());

        responseObserver.onNext(toProto(order));  // Send response
        responseObserver.onCompleted();           // Signal success
    }

    @Override
    public void streamOrderUpdates(GetOrderRequest request,
                                   StreamObserver<OrderUpdate> responseObserver) {
        // Server streaming: push updates as they happen
        订单EventBus.subscribe(request.getOrderId(), update -> {
            if (responseObserver.isReady()) {
                responseObserver.onNext(OrderUpdate.newBuilder()
                    .setOrderId(update.orderId())
                    .setNewStatus(update.status())
                    .setTimestampMillis(update.timestamp())
                    .build());
            }
        });
    }
}
```

### Step 4: Call from a gRPC client

```java
@Component
public class OrderClient {

    private final OrderServiceGrpc.OrderServiceBlockingStub stub;

    public OrderClient(@GrpcClient("order-service") Channel channel) {
        this.stub = OrderServiceGrpc.newBlockingStub(channel)
            .withDeadline(Deadline.after(2, TimeUnit.SECONDS)); // Always set deadlines
    }

    public Order getOrder(String orderId) {
        return stub.getOrder(GetOrderRequest.newBuilder().setOrderId(orderId).build());
        // Throws StatusRuntimeException on error — catch and convert
    }
}
```

### Interceptors (Cross-cutting concerns)

```java
// Server-side interceptor: extract auth token, trace ID
@Component
public class AuthInterceptor implements ServerInterceptor {
    @Override
    public <Q, R> ServerCall.Listener<Q> interceptCall(
            ServerCall<Q, R> call, Metadata headers, ServerCallHandler<Q, R> next) {
        String token = headers.get(AUTH_HEADER_KEY);
        if (!tokenValidator.isValid(token)) {
            call.close(Status.UNAUTHENTICATED.withDescription("Invalid token"), new Metadata());
            return new ServerCall.Listener<>() {};
        }
        Context ctx = Context.current().withValue(USER_KEY, extractUser(token));
        return Contexts.interceptCall(ctx, call, headers, next);
    }
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Missing deadline propagation** | Client calls service A; A calls B without passing deadline; A times out; B keeps running | Always propagate context deadlines: `stub.withDeadline(Context.current().getDeadline())` |
| **Protobuf field number conflict** | Field number reused after field removal → deserialization corruption for old clients | Never reuse field numbers. Mark removed fields with `reserved 5; reserved "old_name";` |
| **Stream not closed on error** | Server throws exception without calling onError(); client hangs | Wrap handler in try-catch; always call `responseObserver.onError(ex)` on failure |
| **Connection pool exhaustion** | Each gRPC channel holds HTTP/2 connections; if all streams exhausted on shared conn | Use grpc channel pool or increase `MAX_CONCURRENT_CALLS_PER_CONNECTION` |
| **gRPC-Web in browser** | Browsers can't do raw HTTP/2; gRPC frames incompatible with XHR | Deploy Envoy gRPC-Web filter, or use Connect protocol (Buf) which is browser-native |
| **Large messages** | Default max message size 4MB; large responses fail with RESOURCE_EXHAUSTED | Increase `maxMessageSize` OR use server streaming to page large results |
| **Schema evolution break** | Change field type (string → int); old clients fail | Never change field types. Add a new field instead. Use `oneof` for evolving options. |
| **Backpressure in streaming** | Fast server overwhelms slow client on bidirectional stream | Check `StreamObserver.isReady()` before sending; use `onReadyHandler` |

---

## 6. Interview Tradeoff Q&A

**Q: When would you use gRPC vs REST?**
> gRPC for: (1) internal microservice mesh at high throughput — binary Protobuf + HTTP/2 multiplexing reduces both latency and bandwidth significantly; (2) strongly-typed cross-team or cross-language contracts where schema drift causes incidents; (3) streaming use cases (server-push metrics, bidirectional chat). REST for: (1) public APIs consumed by browsers and unknown third parties; (2) simple CRUD where JSON readability matters; (3) environments where HTTP/2 is unreliable (some enterprise networks block it).

**Q: How does Protobuf handle schema evolution (backward/forward compatibility)?**
> Protobuf is designed for evolution: adding new optional fields with new field numbers is always backward-compatible (old code ignores unknown fields; new fields default to zero value for old clients). Rules: (1) Never delete a field — mark as `reserved` instead; (2) Never reuse a field number; (3) Never change a field's type; (4) Renaming is fine because encoding uses field numbers, not names. This allows independent deployment of services that use the same proto file.

**Q: How do you implement retry with gRPC?**
> gRPC supports built-in retry policy via service config JSON (can be set via DNS metadata or programmatically). Specify: `maxAttempts`, `initialBackoff`, `maxBackoff`, `backoffMultiplier`, `retryableStatusCodes`. Only retry on `UNAVAILABLE` and `RESOURCE_EXHAUSTED` (idempotent-safe codes). NEVER auto-retry `INVALID_ARGUMENT` or `NOT_FOUND`. Also: always set deadlines on the top-level call so retries don't outlive the caller's timeout budget.

**Q: What is gRPC deadline propagation and why does it matter?**
> When service A handles a request with a 2-second deadline, and calls service B, B's call should inherit the remaining deadline (e.g., 1.7s). Without propagation, B has no deadline — it might keep processing after A's response was discarded, wasting resources and causing a thundering herd of orphaned work. gRPC context propagates deadlines automatically when you pass the context: `stub.withDeadline(Context.current().getDeadline()).myMethod(req)`.

---

## 7. When NOT to Use gRPC

- **Public browser-facing APIs**: browsers don't support raw gRPC (HTTP/2 framing issues). Use REST or GraphQL; wrap gRPC backend with a REST gateway if needed.
- **Simple internal admin scripts**: REST with curl is much easier to debug than a gRPC client. The tooling overhead isn't worth it for low-frequency calls.
- **When you can't enforce schema discipline**: Protobuf's power comes from strict schema evolution rules. If your team doesn't commit to never reusing field numbers / never changing types, you'll have subtle corruption bugs worse than JSON drift.
- **Small teams / early startup**: the toolchain (protoc, buf, generated clients, Envoy) adds significant complexity. Start with REST; migrate to gRPC when throughput or schema discipline justifies it.
