# Problem: Missing Correlation IDs Across Services

**Category:** Observability | **Difficulty:** Medium

## Problem Statement
A request spans API Gateway → Auth → User → Billing. Logs cannot be correlated because `requestId` is missing in downstream logs.

## Constraints
- 20k req/s
- Need end-to-end trace for incidents
- Legacy services mixed stack

## Topics It Touches
- Structured logging
- Distributed tracing
- Context propagation

## Concepts & Algorithms
- MDC/ThreadContext in Java
- HTTP header propagation (`X-Request-Id`, `traceparent`)
- OpenTelemetry span context

## Solution Approach
1. Generate correlation ID at ingress if missing
2. Add to logging MDC and response headers
3. Propagate via client interceptors to downstream services
4. Enforce in logging schema and dashboards

## Success Criteria
- 95%+ logs include correlation ID
- One-click trace from error log to full request path

## Follow-up Questions
1. How to handle async messaging propagation?
2. How to avoid ID spoofing/security issues?
