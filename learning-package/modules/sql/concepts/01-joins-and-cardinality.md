# Joins and Cardinality

## Why It Matters
Most SQL interview mistakes come from misunderstanding row multiplication and filtering order.

## Concepts

1. Inner join: intersection by condition.
2. Left join: retain all left rows.
3. Cardinality drives expected output volume.
4. Predicates in `ON` vs `WHERE` change semantics for outer joins.

## Interview Checkpoints

1. Why can a join produce more rows than either input table?
2. When does moving a filter from `ON` to `WHERE` change results?
3. How does index choice affect join performance?
