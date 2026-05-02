# Access Pattern First Design

## Why This Matters
Data models should be shaped by concrete read and write patterns, not by entity names alone.

## Core Principles
- Start from top queries and write operations.
- Capture latency, cardinality, and fan-out constraints.
- Pick keys and indexes that serve critical paths first.

## Common Mistakes
- Schema-first without query workload.
- Optimizing for rare admin queries over user traffic.
- Ignoring future partition key pressure.
