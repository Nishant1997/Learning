# Problem: Transaction Isolation Anomaly in Inventory

**Category:** Database | **Difficulty:** Hard

## Problem Statement
Two concurrent purchases both read stock=1 and both succeed, resulting in stock=-1.

## Constraints
- 2k orders/sec
- High contention on popular SKUs
- Must prevent oversell

## Topics It Touches
- Isolation levels
- Lost update / write skew
- Locking vs optimistic concurrency

## Concepts & Algorithms
- `SELECT ... FOR UPDATE`
- Optimistic version column (CAS update)
- Serializable vs repeatable read tradeoffs

## Solution Approach
1. Use transactional update with condition:
   `UPDATE inventory SET qty = qty - 1 WHERE sku=? AND qty > 0`
2. Check affected rows == 1 to confirm success
3. Add retry policy for transient conflicts

## Follow-up Questions
1. Pessimistic lock vs optimistic versioning?
2. How to scale across shards?
