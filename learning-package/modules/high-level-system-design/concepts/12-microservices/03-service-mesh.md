# Service Mesh — Istio, Envoy, mTLS, Circuit Breaking, and Observability

---

## 1. What It Is and the Problem It Solves

As microservices multiply, every service team must solve the same cross-cutting concerns:
- How do I retry failed calls?
- How do I get circuit breaking?
- How do I add TLS between services?
- How do I get distributed tracing?
- How do I enforce traffic policies?

Without a service mesh, each team implements this in application code (Spring Retry, Resilience4j, etc.) — duplicated across 100 services in potentially different languages.

A **service mesh** moves this logic out of the application and into the infrastructure layer via a **sidecar proxy** pattern.

```
Without Service Mesh:
  ┌────────────────────────────────┐
  │  Order Service (Java)          │
  │  - HTTP client code            │
  │  - Retry logic                 │
  │  - Circuit breaker             │
  │  - TLS setup                   │
  │  - Tracing instrumentation     │
  │  - Metrics collection          │
  └────────────────────────────────┘

With Service Mesh (Istio/Envoy):
  ┌──────────────────────────────────────┐
  │  Order Service Pod                   │
  │  ┌──────────────┐  ┌──────────────┐ │
  │  │ App Container│  │Envoy Sidecar │ │  ← Injected by Istio automatically
  │  │  (plain HTTP)│  │ Proxy        │ │
  │  │  No retry    │←→│ - TLS/mTLS  │ │
  │  │  No circuit  │  │ - Retries   │ │
  │  │  No tracing  │  │ - Circuit   │ │
  │  │  code needed │  │   breaker   │ │
  │  └──────────────┘  │ - Tracing   │ │
  │                    │ - Metrics   │ │
  │                    └──────────────┘ │
  └──────────────────────────────────────┘
```

All traffic (inbound and outbound) is intercepted by Envoy via iptables rules.

---

## 2. How It Works

### Istio Architecture

```
Control Plane (Istiod):
  ┌─────────────────────────────────────────────┐
  │  Istiod                                     │
  │  ├── Pilot: Pushes routing config to proxies │
  │  ├── Citadel: Certificate authority (mTLS)   │
  │  └── Galley: Config validation               │
  └─────────────────────────────────────────────┘
                    ↕ xDS (discovery) protocol
Data Plane (Envoy sidecars in each pod):
  [Order Service + Envoy] ←──TLS──→ [Payment Service + Envoy]
  [Product Service + Envoy] ←─────→ [Inventory Service + Envoy]
```

### Mutual TLS (mTLS)

```
Standard TLS: Client verifies server's certificate.
             Client: "Is this really payment.svc?"
             Server: presents certificate → Client validates

mTLS: Both sides present certificates.
             Order Service Envoy: "Here's my cert (I am order.svc)"
             Payment Service Envoy: "Here's my cert (I am payment.svc)"
             Both verify each other → encrypted + authenticated

Istio Citadel:
  - Issues service identity certificates (SPIFFE format: spiffe://cluster.local/ns/default/sa/order-service)
  - Rotates certificates automatically every 24hr
  - Application code never touches certificates or keys

PeerAuthentication policy (enforce mTLS):
apiVersion: security.istio.io/v1beta1
kind: PeerAuthentication
metadata:
  name: default
  namespace: default
spec:
  mtls:
    mode: STRICT   # Reject plaintext; all services must use mTLS
```

### Traffic Management

```yaml
# VirtualService — Route traffic with fine-grained rules
apiVersion: networking.istio.io/v1alpha3
kind: VirtualService
metadata:
  name: product-service
spec:
  hosts:
    - product-service
  http:
    # Canary deployment: 5% to v2, 95% to v1
    - route:
        - destination:
            host: product-service
            subset: v1
          weight: 95
        - destination:
            host: product-service
            subset: v2
          weight: 5

    # Retry configuration (cross-cutting, no code change needed)
    - retries:
        attempts: 3
        perTryTimeout: 2s
        retryOn: 5xx,reset,connect-failure

    # Timeout
    - timeout: 10s

    # Fault injection for chaos testing
    - fault:
        delay:
          percentage:
            value: 10
          fixedDelay: 5s    # Inject 5s delay to 10% of traffic
        abort:
          percentage:
            value: 5
          httpStatus: 500   # Return 500 to 5% of traffic

---
# DestinationRule — Define subsets + circuit breaker
apiVersion: networking.istio.io/v1alpha3
kind: DestinationRule
metadata:
  name: product-service
spec:
  host: product-service
  trafficPolicy:
    connectionPool:
      http:
        http1MaxPendingRequests: 100
        http2MaxRequests: 1000
      tcp:
        maxConnections: 100
    outlierDetection:               # Circuit breaker (Envoy terminology)
      consecutiveGatewayErrors: 5  # After 5 consecutive errors
      interval: 30s                 # in a 30s window
      baseEjectionTime: 30s         # Eject instance for 30s
      maxEjectionPercent: 50        # Max 50% of instances ejected at once
  subsets:
    - name: v1
      labels:
        version: v1
    - name: v2
      labels:
        version: v2
```

### Observability (Out of the Box)

Istio's Envoy proxies automatically emit:

```
Metrics (Prometheus):
  istio_requests_total{source="order-svc", dest="payment-svc", code="200"}
  istio_request_duration_milliseconds{...}
  istio_request_bytes{...}
  → Visualized in Grafana (Istio dashboard pre-built)

Distributed Tracing (Jaeger / Zipkin):
  Envoy automatically propagates trace headers (B3 format / W3C TraceContext)
  - Requires app to forward headers: x-request-id, x-b3-traceid, x-b3-spanid
  - One trace spans Order → Payment → Inventory automatically

Service Graph (Kiali):
  Real-time visualization of which services call which
  Traffic flow rates, error rates, mTLS status all visible in Kiali UI
```

### Authorization Policy

```yaml
# Only Order Service can call Payment Service's /v1/pay endpoint
apiVersion: security.istio.io/v1beta1
kind: AuthorizationPolicy
metadata:
  name: payment-policy
  namespace: default
spec:
  selector:
    matchLabels:
      app: payment-service
  rules:
    - from:
        - source:
            principals: ["cluster.local/ns/default/sa/order-service"]
      to:
        - operation:
            methods: ["POST"]
            paths: ["/v1/pay"]
```

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **Istio** | Most feature-rich OSS service mesh; Envoy sidecar; actively developed |
| **Linkerd** | Simpler than Istio; Rust-based proxy (lower resource use); great for getting started |
| **Consul Connect** | HashiCorp; integrates with Consul service discovery |
| **AWS App Mesh** | Managed Envoy-based mesh; integrates with ECS/EKS; less featured than Istio |
| **AWS EKS with Istio** | Self-managed Istio on EKS; most control |
| **Kong Mesh** | Built on Kuma; multi-zone support |
| **Cilium** | eBPF-based (kernel level); higher performance; service mesh + network policy |

---

## 4. How to Build Without a Service Mesh (Spring Resilience4j)

If you don't have a service mesh, implement these patterns in application code:

```java
// Resilience4j circuit breaker + retry at application level
@Service
public class ProductServiceClient {

    @CircuitBreaker(name = "productService", fallbackMethod = "fallbackProduct")
    @Retry(name = "productService")
    @TimeLimiter(name = "productService")
    public CompletableFuture<ProductDto> getProduct(UUID id) {
        return CompletableFuture.supplyAsync(() ->
            restTemplate.getForObject("/products/" + id, ProductDto.class));
    }

    public CompletableFuture<ProductDto> fallbackProduct(UUID id, Exception e) {
        log.warn("Circuit open for product {}, returning cached", id, e);
        return CompletableFuture.completedFuture(cache.get(id));
    }
}

# application.yml circuit breaker config
resilience4j:
  circuitbreaker:
    instances:
      productService:
        slidingWindowSize: 10
        failureRateThreshold: 50    # Open if >50% fail in last 10 calls
        waitDurationInOpenState: 30s
        permittedNumberOfCallsInHalfOpenState: 3
  retry:
    instances:
      productService:
        maxAttempts: 3
        waitDuration: 500ms
        exponentialBackoffMultiplier: 2
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Sidecar resource overhead** | Each pod gets an Envoy proxy → +50-100MB RAM, +2-5ms latency per hop | Profile resource overhead; Cilium eBPF avoids per-pod sidecar (kernel-level proxy) |
| **Certificate rotation disruption** | Citadel rotates certs; proxies must reload without dropping connections | Istio handles graceful rotation; test in staging; monitor cert expiry metrics |
| **Control plane unavailability** | Istiod down → Envoy proxies keep last known config (fail open) | Ensure Istiod runs as HA (2-3 replicas); control plane failure ≠ data plane failure |
| **mTLS breaks existing health checks** | K8s kubelet health checks hit the pod directly, not through Envoy; mTLS STRICT breaks health checks | Use `PERMISSIVE` mode during migration, then `STRICT`; configure readiness probes through Envoy |
| **Config rollout delay** | VirtualService/DestinationRule changes take time to propagate to all Envoy proxies | Monitor with `istioctl proxy-status`; gradual rollout verifies propagation before canary proceeds |
| **Debug complexity** | Traffic goes through iptables → Envoy → app → Envoy → iptables; hard to trace | `istioctl proxy-config cluster <pod>` shows current config; `kubectl logs <pod> -c istio-proxy` for Envoy logs |

---

## 6. Interview Tradeoff Q&A

**Q: What is the sidecar pattern and why is it used in service meshes?**
> The sidecar pattern co-locates a helper process (Envoy proxy) in the same pod as the application container. They share network namespace — all traffic entering or leaving the app can be intercepted by the sidecar via iptables rules, without any code changes in the application. The application writes plain HTTP; the sidecar handles TLS termination, retries, circuit breaking, metrics, and tracing. The pattern separates cross-cutting infrastructure concerns from business logic, making the mesh features language-agnostic and uniformly applied across all services. No single service team needs to know how Envoy works.

**Q: What is mTLS and why does a service mesh use it internally?**
> Standard TLS authenticates the server to the client ("I am really payment.example.com"). mTLS (mutual TLS) additionally authenticates the client to the server — both present certificates. In a microservices cluster, this means: when Order Service calls Payment Service, Payment Service's Envoy verifies that the caller is genuinely the Order Service (via its SPIFFE certificate), not a rogue pod or attacker who gained network access. Without mTLS, any pod in the cluster can call any other pod — internal network trust is implicit. With mTLS, identity is cryptographically enforced. The service mesh (Istio Citadel) acts as the certificate authority, automatically issuing and rotating identity certs.

**Q: When would you use a service mesh vs application-level libraries (Resilience4j)?**
> **Service mesh when**: you have 10+ microservices in multiple languages; you want uniform policy enforcement without requiring every team to implement and configure resilience libraries; you need network-level observability (service graph, distributed tracing from infrastructure); security (mTLS + AuthorizationPolicy) is a compliance requirement. **Application libraries when**: you have a small number of services in one language; you need fine-grained control over retry/circuit-breaker logic per call type; you can't accept the complexity and resource overhead of a service mesh; your K8s skills are limited. For many teams: start with application libraries, adopt a service mesh when the cross-cutting policy becomes painful to manage per-service.

**Q: How does a service mesh enable canary deployments?**
> With Istio: deploy the new version (v2) alongside the old (v1) as a separate Kubernetes Deployment, using a different label (e.g., `version: v2`). Create a DestinationRule with two subsets (v1, v2). Create a VirtualService that routes 95% of traffic to v1, 5% to v2. Monitor v2 metrics (error rate, latency). If healthy, gradually shift weight: 90/10, 75/25, 0/100. If v2 is bad, set weight back to 100% v1. This is done by editing a Kubernetes config file — no code changes, no re-deployment, fully automated. Without a service mesh, similar canary requires the load balancer or the API gateway to support traffic splitting, which varies by implementation.

---

## 7. When NOT to Use a Service Mesh

- **Small number of services (< 5-10)**: the operational overhead (learning curve, debugging complexity, resource cost) is not justified. Spring Resilience4j in each service is simpler.
- **Non-Kubernetes deployments**: service meshes are Kubernetes-native. On bare metal or traditional VMs, they require significant setup. Consul Connect was designed for this, but it's still complex.
- **Latency-critical hot paths (<5ms SLA)**: Envoy adds 1-5ms per hop. For extremely latency-sensitive paths, consider bypassing the mesh for specific routes.
- **Teams lacking K8s/Istio expertise**: a misconfigured Istio setup can make debugging extremely difficult and introduce subtle networking bugs (e.g., STRICT mTLS breaking health checks). Invest in training before adoption.
