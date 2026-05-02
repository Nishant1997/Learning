# Distributed Job Queue

## Goal
Run asynchronous tasks reliably with retries and ordering constraints.

## Core Design
- Producers enqueue jobs.
- Workers claim jobs with visibility timeout.
- Retry policy with exponential backoff.
- Dead-letter queue for poison jobs.

## Data Model
- Job payload, status, attempts, next_run_at.

## Scaling Notes
- Partition queues by tenant/priority.
- Worker autoscaling on queue depth.
- Idempotent handlers required.