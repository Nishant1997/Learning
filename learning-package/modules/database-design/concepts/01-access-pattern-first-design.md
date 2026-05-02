# Access-Pattern-First Database Design

## Principle
Design schema and storage from read/write access patterns, not from entity diagrams alone.

## Steps

1. List top queries and update paths.
2. Identify latency and consistency targets.
3. Choose normalization level accordingly.
4. Add indexes driven by real predicates and joins.
5. Re-evaluate with growth assumptions.

## Interview Checkpoints

1. When should you denormalize intentionally?
2. How do write amplification and index count interact?
3. Which query patterns justify composite indexes?
