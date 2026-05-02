# Distributed ID Generator

## Goal
Generate unique, sortable IDs without central bottlenecks.

## Core Design
- Snowflake-like 64-bit ID:
  - timestamp bits
  - machine/node bits
  - sequence bits

## Constraints
- Handle clock skew.
- Maintain monotonicity per node.

## Scaling Notes
- Assign node IDs via coordination service.
- Fallback strategy when clock moves backward.