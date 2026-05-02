# Filtering, Projection, and Conditional Logic - Practice

## Problem 1
- Problem statement: Build a baseline query solving the primary pattern for this concept.
- Expected approach hint: Start from output grain and keep SQL minimal.
- Acceptance criteria: Correct output for normal and edge-case rows.

## Problem 2
- Problem statement: Rewrite an overly complex query into readable stages.
- Expected approach hint: Use CTEs and explicit naming.
- Acceptance criteria: Same output with clearer query structure.

## Problem 3
- Problem statement: Diagnose and fix a correctness bug.
- Expected approach hint: Add row-level checkpoints after each transformation.
- Acceptance criteria: Bug reproduced, fixed, and explained.

## Problem 4
- Problem statement: Optimize a slow query for larger data.
- Expected approach hint: Compare plans and remove non-sargable predicates.
- Acceptance criteria: Improved plan and lower runtime.

## Problem 5
- Problem statement: Provide interview-fast and production-safe versions of the same solution.
- Expected approach hint: Keep one concise version and one explicit, guardrail-heavy version.
- Acceptance criteria: Tradeoffs documented in 3 to 5 lines.
