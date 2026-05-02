# Training Issues - write paths and idempotency

- Foundation: design idempotent create and update operations.
- Extensibility: add async side effects without duplicate processing.
- Correctness: handle out-of-order retries and conflicts.
- Quality: verify dedup strategy under load.
- Interview: explain idempotency key lifecycle and storage choices.
