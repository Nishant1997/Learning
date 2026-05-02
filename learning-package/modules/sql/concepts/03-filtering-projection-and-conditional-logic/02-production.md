# Filtering, Projection, and Conditional Logic - Production Issues

## Issue Type 1: Correctness drift
- Symptoms: Dashboard, API, or export results do not match source truth.
- How to identify: Reconcile by grain, then compare row-level deltas.
- Root cause pattern: Wrong join logic, filter placement, null semantics, or aggregation stage.
- Fix: Rebuild query step-by-step using CTE checkpoints.

```sql
-- Use staged checkpoints to locate mismatch
WITH step1 AS (
  SELECT * FROM source_table
),
step2 AS (
  SELECT * FROM step1 WHERE status = 'ACTIVE'
),
step3 AS (
  SELECT key_id, COUNT(*) AS c FROM step2 GROUP BY key_id
)
SELECT * FROM step3 ORDER BY key_id;
```

## Issue Type 2: Performance regression
- Symptoms: Sudden latency spike with unchanged query text.
- How to identify: Compare before/after plans and scanned row counts.
- Root cause pattern: Data growth, stale statistics, non-sargable predicates, or index mismatch.
- Fix: Rewrite predicate, adjust index strategy, and verify plan improvement.

```sql
-- Non-sargable (avoid)
WHERE DATE(created_at) = DATE '2026-05-01'

-- Sargable rewrite
WHERE created_at >= TIMESTAMP '2026-05-01 00:00:00'
  AND created_at <  TIMESTAMP '2026-05-02 00:00:00'
```

## Issue Type 3: Operational instability
- Symptoms: Lock waits, deadlocks, retries, or timeout storms.
- How to identify: Inspect lock views, top statements, and transaction duration.
- Root cause pattern: Long transactions, hot keys, and broad update predicates.
- Fix: Batch writes, shorten transactions, and enforce retryable error handling.

## Interview Checkpoints
1. How do you separate mitigation from root-cause fix?
2. How do you prove your fix is correct?
3. How do you prevent recurrence?
