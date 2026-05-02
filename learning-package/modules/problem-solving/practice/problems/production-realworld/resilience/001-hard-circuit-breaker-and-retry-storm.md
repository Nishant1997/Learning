# Problem: Retry Storm on Downstream Failure

**Category:** Resilience | **Difficulty:** Hard

## Problem Statement
Downstream payment provider slows down. Upstream service retries aggressively, amplifying traffic and causing a full outage.

## Constraints
- Downstream p99 spikes from 200ms to 8s
- Upstream 15k rps
- SLO: <1% failed requests

## Topics It Touches
- Retry policies
- Circuit breaker
- Bulkheads and timeouts

## Concepts & Algorithms
- Exponential backoff + jitter
- Circuit breaker states (closed/open/half-open)
- Timeout budgets and hedging avoidance

## Solution Approach
1. Set strict timeout (e.g., 800ms)
2. Retries max 2 with exponential backoff + jitter
3. Open circuit on failure rate threshold
4. Provide fallback response where possible
5. Isolate thread pools to avoid global starvation

## Metrics to Track
- Retry count, breaker open time, fallback rate, downstream latency

## Follow-up Questions
1. How to choose threshold values?
2. Should non-idempotent calls be retried?
