# Solution 06: Production Readiness Capstone

## Scenario Restatement
Design a production-ready Spring order service for peak 10k requests/second.

## Use Cases
1. High-throughput order placement with strict consistency for inventory and payment.
2. Security-sensitive operations requiring role and resource-owner authorization.
3. External dependency degradation while maintaining customer-facing availability.
4. Fast incident detection and rollback during canary rollouts.

## Target Architecture (Text)
1. API Layer:
- `OrderController`, `Validation`, unified error handler.

2. Service Layer:
- `CheckoutService`, `InventoryService`, `PaymentService`, idempotency policy.

3. Data Layer:
- Orders table, Inventory table, Idempotency table.
- Atomic stock reserve query and transaction boundaries.

4. Security:
- OAuth2 resource server, method-level authorization, request-scoped identity checks.

5. Resilience:
- Timeout/retry/breaker for payment and catalog dependencies.
- Fallback behavior for non-critical data.

6. Observability:
- Correlation id, traces on dependency boundaries, SLO alerts.

## Failure-Mode Matrix (Sample)
1. Duplicate retry request:
- Mitigation: idempotency key + request hash.

2. Inventory race:
- Mitigation: atomic conditional update.

3. Payment provider slowness:
- Mitigation: timeout + breaker + fallback + alert.

4. Auth regression during key rotation:
- Mitigation: issuer/audience checks and JWK refresh.

## Test Strategy by Layer
1. Unit:
- Validation rules, policy logic, mapper correctness.

2. Integration:
- Controller + DB transaction behavior, authorization allow/deny.

3. Contract:
- Backward-compatible API response and error envelope shape.

4. Resilience:
- Failure injection for timeout, 5xx, partial outages.

## SLO and Alerts Proposal
1. Availability SLO:
- 99.95% monthly successful responses for checkout.

2. Latency SLO:
- p95 < 250 ms for `POST /v1/orders` under normal dependency health.

3. Alert thresholds:
- Error budget burn-rate fast window > 14x (5m/1h).
- p95 > 400 ms for 10 minutes.
- Dependency breaker open > 5 minutes.

## Canary and Rollback Criteria
1. Canary promotion criteria:
- Error rate within 10% of baseline.
- p95 latency within 15% of baseline.
- No authz deny anomaly.

2. Rollback trigger:
- Error rate >2x baseline for 5 minutes or SLO burn-rate alert firing.

3. Rollback action:
- Revert to last stable release and disable new risky flags.

## Minimal Code Skeleton
```java
@RestController
@RequestMapping("/v1/orders")
class OrderController {
    @PostMapping
    ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest req,
                                         @RequestHeader("Idempotency-Key") String idemKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutService.create(req, idemKey));
    }
}

@Service
class CheckoutService {
    @Transactional
    public OrderResponse create(CreateOrderRequest req, String idemKey) {
        // 1) idempotency check
        // 2) reserve inventory atomically
        // 3) call payment with resilience
        // 4) persist order
        return new OrderResponse("order-123", "CREATED");
    }
}
```

## Review Checklist
1. Every critical write path is idempotent or conflict-safe.
2. Authorization is verified at endpoint and business method levels.
3. Each external dependency has timeout, retry policy, and breaker settings.
4. Dashboards and runbooks exist before production rollout.
