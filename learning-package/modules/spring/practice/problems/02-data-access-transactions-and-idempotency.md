# Problem Set 02: Data Access, Transactions, and Idempotency

## Problem 1: Duplicate Order Creation on Retry
Gateway retries create duplicate orders.

Tasks:
1. Design idempotency key storage and lifecycle.
2. Define behavior for same key with different payload.
3. Define metrics to prove duplicate prevention is working.

## Problem 2: Inventory Oversell Under Concurrency
Two concurrent purchases both succeed when stock is one.

Tasks:
1. Design transaction-safe stock update flow.
2. Choose isolation or atomic update strategy and justify.
3. Define conflict handling and user-facing behavior.

## Problem 3: Query Performance Regression
Endpoint latency regresses due to query pattern drift.

Tasks:
1. Identify query anti-pattern and fix strategy.
2. Add regression checks for query count and latency.
3. Define rollout guardrail for DB load increase.
