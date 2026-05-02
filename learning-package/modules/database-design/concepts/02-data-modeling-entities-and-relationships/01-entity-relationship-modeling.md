# Data Modeling: Entities and Relationships

## Why This Matters
Clear entity boundaries and relationship ownership prevent integrity bugs and simplify evolution.

## Core Principles
- Model identity and lifecycle explicitly.
- Define cardinality and ownership for relationships.
- Keep invariants close to data ownership boundaries.

## Common Mistakes
- Overusing many-to-many without ownership clarity.
- Mixing domain and storage concerns in one model.
- Ignoring deletion/retention semantics.
