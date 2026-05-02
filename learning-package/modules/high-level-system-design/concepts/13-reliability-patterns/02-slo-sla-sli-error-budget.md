# SLO, SLA, SLI, and Error Budgets — Measuring and Managing Reliability

---

## 1. What It Is and the Problem It Solves

How reliable should a system be? "100% uptime" sounds good but is unachievable and counterproductive — it would prevent any deployments or changes. SRE (Site Reliability Engineering) provides a framework for making **explicit, measurable reliability agreements** and using error budgets to balance reliability with feature velocity.

```
Without SLOs:
  Engineering: "We need to deploy the new feature."
  Operations: "We can't risk downtime."
  → Philosophical argument with no resolution

With SLOs and Error Budgets:
  SLO: 99.9% availability over 30 days (error budget = 43.2 min/month downtime)
  Current burn rate: 30 min used already this month
  → Remaining budget: 13.2 min
  → Risky deployment requires ~20 min mitigation window → cannot deploy this month
  → Engineering and Ops share the same data; decision is objective
```

---

## 2. The Definitions

### SLI — Service Level Indicator (the measurement)

A quantitative measurement of service behavior from the user's perspective.

```
Good SLIs:
  - Availability: % of requests that returned a non-5xx response
  - Latency: % of requests served in < 200ms (p50, p95, p99)
  - Error rate: % of requests that resulted in an error
  - Throughput: requests per second processed successfully
  - Data freshness: % of queries returning data updated within 1 hour

Poor SLIs (don't use):
  - CPU usage (internal system metric, not user-facing)
  - Memory utilization
  - Build success rate (not about user experience)
```

### SLO — Service Level Objective (the target)

A goal for how good the SLI should be over a time window.

```
Examples:
  - 99.9% of HTTP requests return non-5xx over a 30-day rolling window
  - 95% of requests served in < 200ms at p99 over a 7-day window
  - 99.95% of read queries return data less than 60 seconds old
  - 99.5% of payment transactions complete successfully over 30 days

Time windows: rolling (last 30 days) or calendar-based (month, quarter)
Rolling is preferred: avoids cliff effects at month boundary
```

### SLA — Service Level Agreement (the contract with customers)

A legal/commercial commitment, usually less strict than internal SLOs (because you need buffer for unexpected situations), with consequences for violations (credits, refunds).

```
Internal SLO: 99.9% availability (18 min/month downtime budget)
External SLA: 99.5% availability → violation → customer gets 10% bill credit

Buffer between SLO and SLA: intentional — your SLO gives you room to fix an incident
before your SLA is violated

Major cloud SLAs:
  AWS EC2:          99.99% (compute)
  AWS S3:           99.99% (durability 99.999999999%)
  GCP GKE:          99.95%
  Azure SQL DB:     99.99%
```

### Error Budget

```
Error budget = 1 - SLO target (expressed as allowed failure)
For 99.9% SLO over 30 days (43,200 min):
  Budget = 0.1% × 43,200 = 43.2 minutes of downtime OR
           0.1% × total requests = allowed error count

Example with request count:
  1M requests/day × 30 days = 30M requests
  Error budget = 0.1% × 30M = 30,000 allowed errors per month
  At 500 errors/hr, budget exhausted in: 30,000 / 500 = 60 hours = 2.5 days
```

---

## 3. Error Budget Burn Rate and Alerting

A burn rate of 1 = consuming budget at exactly the SLO-allowed rate (will exactly exhaust budget at end of window). Burn rate > 1 = burning faster, budget will be exhausted early.

```
Burn rate calculation:
  Measurement window: 1 hour
  Requests in 1 hour: 100,000
  Errors in 1 hour: 200 → 0.2% error rate
  SLO target: 99.9% → allowed error rate: 0.1%
  Burn rate = 0.2% / 0.1% = 2.0x (burning budget at 2x the allowed rate)

  At burn rate 2x: budget exhausted in 30 days / 2 = 15 days

Multi-window alerting (Google's recommendation):
  Alert 1: Burn rate > 14.4x over 1 hour   → Page immediately (budget gone in ~2 hours)
  Alert 2: Burn rate > 6x  over 6 hours    → Page (budget gone in ~5 days)
  Ticket:  Burn rate > 3x  over 3 days     → Create ticket (budget gone in ~10 days)
  Review:  Burn rate > 1x  over 30 days    → Monthly review
```

### Prometheus + Alertmanager SLO Alerts

```yaml
# Prometheus recording rules — pre-compute error rates
groups:
  - name: slo-rules
    interval: 30s
    rules:
      # 5xx error rate over 1 minute
      - record: job:http_request_error_rate:1m
        expr: |
          sum(rate(http_requests_total{status=~"5.."}[1m]))
          /
          sum(rate(http_requests_total[1m]))

      # 5xx error rate over 5 minutes
      - record: job:http_request_error_rate:5m
        expr: |
          sum(rate(http_requests_total{status=~"5.."}[5m]))
          /
          sum(rate(http_requests_total[5m]))

# Alertmanager rules — multi-window burn rate
  - name: slo-alerts
    rules:
      - alert: HighErrorBudgetBurnRate
        expr: |
          (job:http_request_error_rate:1m > (14.4 * 0.001))
          AND
          (job:http_request_error_rate:5m > (14.4 * 0.001))
        for: 2m
        labels:
          severity: page
        annotations:
          summary: "Error budget burning at >14.4x rate — page on-call"
          description: "Error rate: {{ $value | humanizePercentage }}"

      - alert: ModerateErrorBudgetBurnRate
        expr: |
          (job:http_request_error_rate:30m > (6 * 0.001))
          AND
          (job:http_request_error_rate:6h > (6 * 0.001))
        for: 15m
        labels:
          severity: page
        annotations:
          summary: "Error budget burning at >6x rate"
```

---

## 4. Error Budget Policy

An explicit team agreement on what happens when the error budget is spent:

```
Error Budget Policy:
  1. Budget > 50% remaining: feature development proceeds normally
  2. Budget 10-50% remaining: team must prioritize reliability improvements
     alongside features; no risky deployments
  3. Budget < 10% remaining: feature freeze; all engineering work goes to
     reliability and root-cause analysis
  4. Budget exhausted: emergency mode; customer communications required;
     post-mortem within 48 hours; all deploys need VPEngineering approval

Budget resets: monthly (rolling window) or at start of new quarter
Overspend carryover: teams exceeding budget two months in a row must
  present remediation plan to engineering leadership
```

---

## 5. Defining Good SLOs

**SLO design process:**

1. **Understand user journey**: what operations matter to users? Checkout, search, login.
2. **Measure SLIs from CUJs (Critical User Journeys)**: don't measure internal metrics — measure what the user experiences.
3. **Establish baseline**: what is the current SLI? Start with achievable SLOs slightly better than current performance.
4. **Avoid 100% SLOs**: 100% is impossible and removes all flexibility. Even 99.99% means only 4.4 min/month.
5. **Fewer, meaningful SLOs**: 2-5 SLOs per service. More becomes noise.

```
Recommended SLO targets by user impact:
  Consumer-facing API:      99.9%  (43 min/month)
  Internal B2B services:    99.5%  (3.6 hr/month)
  Batch processing:         95%    (36 hr/month)
  Best-effort analytics:    90%    (72 hr/month)

Do NOT set the same SLO for everything — it misaligns priorities
```

---

## 6. Toil and Reliability Work

**Toil**: manual, repetitive operational work that doesn't improve the system long-term. Restarts, manual scaling, manual deployments. SRE principle: **less than 50% of an SRE's time should be toil** — the rest is engineering that eliminates toil.

Reliability work that consumes error budget should be categorized:
- **Infrastructure failures**: improve fault tolerance, redundancy
- **Software bugs**: improve testing, staged rollouts, feature flags
- **Capacity issues**: improve autoscaling, capacity planning
- **Human error (operations)**: improve runbooks, automation, deployment safeguards

---

## 7. Available Tools

| Tool | Notes |
|------|-------|
| **Prometheus + Alertmanager** | Recording rules for SLIs; multi-window burn rate alerts |
| **Grafana** | SLO dashboards; burn rate visualization; error budget graphs |
| **Datadog SLOs** | Native SLO tracking; burn rate alerts; automatic error budget calculation |
| **New Relic SLOs** | Similar to Datadog; integrated APM |
| **Google Cloud Monitoring SLOs** | Built-in SLO features for GCP services |
| **Nobl9** | Dedicated SLO management platform; multi-source |
| **Sloth** | OpenSource spec-based SLO generator → Prometheus rules |

---

## 8. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **SLO set too high** | Achievable only with zero deployments; budget exhausted by planned maintenance | Follow SLA < SLO principle; set planned maintenance windows; planned outages with user communication don't count if disclosed |
| **Gaming SLOs** | Team excludes errors from measurement window during known incidents to preserve budget | SLI measurement should be independent of team control; use external monitoring (synthetic checks); error budget reviewed by separate team |
| **Alert fatigue** | Too many SLO alerts, all paging on-call → engineers stop responding | Multi-window burn rate (not raw error count) reduces false positives; only page on fast-burn rates |
| **Availability SLO misses latency** | 100% of requests succeed but all take 10 seconds → users don't care about availability | Define SLOs on both availability AND latency: "99.9% of requests succeed AND 95% respond within 500ms" |
| **SLO window mismatch** | Rolling 30-day SLO vs weekly release cycle → burn at end of month not caught until too late | Add short-window burn rate alerts; 1h and 6h windows catch fast burns early |

---

## 9. Interview Tradeoff Q&A

**Q: What is an error budget and how does an engineering team use it?**
> Error budget = the allowed amount of unreliability implicit in an SLO. For a 99.9% SLO, the error budget is 0.1% over the window — about 43 minutes of downtime per month. The team uses it to make data-driven decisions about risk: when budget is plentiful, they can deploy more aggressively. When budget is nearly exhausted, they slow down risky changes. When the budget runs out, it triggers a freeze on deploys while reliability issues are addressed. The key insight: error budget makes the reliability vs. velocity trade-off explicit and numeric instead of a political argument between dev and ops.

**Q: What is the difference between SLI, SLO, and SLA?**
> **SLI** (Service Level Indicator) is the measurement: the actual data (e.g., 0.15% error rate this hour). **SLO** (Service Level Objective) is the internal target (e.g., less than 0.1% error rate over 30 days). **SLA** (Service Level Agreement) is the external, customer-facing commitment with legal/financial consequences for violation (e.g., 99.5% uptime guaranteed, else customer gets a credit). The SLA is always less strict than the SLO — you need buffer between your internal target and your contractual commitment. If your SLO and SLA are the same, a brief incident that violates your SLO immediately violates your customer contract.

**Q: How do you set up alerting on SLOs without causing alert fatigue?**
> The key is **multi-window burn rate alerting** rather than alerting on absolute error counts or simple thresholds. (1) Fast burn alert: if burn rate > 14.4x over a 1-hour window confirmed by a 5-minute window → page immediately (budget gone in ~2 hours). (2) Slow burn alert: burn rate > 6x over 6 hours → page (budget gone in ~5 days). (3) Slow ticket: burn rate > 3x over 3 days → create ticket. This has two benefits: fast fires get caught fast; slow degradation (easy to miss with threshold alerts) gets caught too. Using two windows prevents noise from brief spikes — both windows must confirm the burn rate.

**Q: If you were designing an SLO for a payment processing service, what metrics would you use?**
> Payment SLOs should cover: (1) **Success rate**: % of payment transactions that complete without error — separate from HTTP availability because a 200 response that says "payment failed" is still a bad outcome. Target: 99.95%+. (2) **Transaction latency**: p95 < 3s, p99 < 10s — users abandon after ~3s. (3) **End-to-end consistency**: % of successful charges that appear in the customer's payment history within 30 seconds — catches async processing failures. (4) **Refund SLO**: % of refunds processed within 5 business days — business SLO, not just technical. Avoid using HTTP 500 rate alone — a payment service could return 200 but silently queue failures. Measure at the business transaction level.

---

## 10. When NOT to Use Formal SLOs

- **Very early-stage startups**: when you have 100 users and are still finding product-market fit, formal SLOs take time better spent building features. Start informal and formalize at meaningful scale.
- **Internal tools used by <50 people with high fault tolerance**: a developer build dashboard doesn't need a 99.9% SLO. Appropriate targets for non-critical internal tools: ~95%.
- **When you have no monitoring**: you cannot set SLOs against metrics you're not collecting. Instrument first; set SLOs after establishing a measurement baseline.
