# Problem: Out-of-Order Event Processing

**Category:** Distributed Systems | **Difficulty:** Hard

## Problem Statement
Order status events (`CREATED`, `PAID`, `SHIPPED`, `DELIVERED`) arrive out of order in Kafka consumers, causing invalid state transitions.

## Constraints
- 5M events/day
- Duplicate and delayed events possible
- Must maintain valid order lifecycle

## Topics It Touches
- Event-driven architecture
- Idempotency
- Ordering guarantees

## Concepts & Algorithms
- Partition by aggregate key (orderId)
- Version numbers / sequence checks
- State machine validation
- Exactly-once processing tradeoffs

## Solution Approach
1. Ensure producer keys by `orderId` to preserve partition order
2. Persist latest sequence/version per order
3. Reject/park stale events and retry later
4. Make handlers idempotent by eventId

## Complexity Analysis
- O(1) per event for state validation (with key-value store)

## Follow-up Questions
1. How to handle missing intermediate events?
2. What if repartitioning breaks ordering?
