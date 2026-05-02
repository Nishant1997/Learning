# Fan-Out and Hot Partition Handling

## What
Fan-out pushes one event/update to many consumers. Hot partition is uneven load concentrated on one shard/key.

## Why
At scale, skewed access patterns can melt one node while others stay idle.

## How
### Fan-out models
- Fan-out on write: precompute per-user feeds (fast read, heavy write).
- Fan-out on read: merge at query time (light write, heavier read).
- Hybrid: write fan-out for normal users, read fan-out for celebrities.

### Hot partition controls
- Better partition key design.
- Key bucketing (suffix sharding).
- Cache hot keys aggressively.
- Backpressure and queueing.

## Build From Scratch
- Publish events to Kafka topic.
- Use partition key = entity ID when order matters.
- For hot keys, split into `key_0...key_9` and aggregate on read.

## Managed Services
- Kafka/MSK/Event Hubs for fan-out streams.
- Redis/ElastiCache for hot read absorption.
- CDN for edge hot object caching.

## Failure Modes
- Celebrity fan-out spike -> queue lag, write amplification.
- Skewed partition key -> one consumer overloaded.
- Cache stampede -> backend collapse.

## Interview Q&A
Q: Fan-out on write vs read?
A: Write fan-out optimizes read latency; read fan-out reduces write amplification. Use hybrid for very high skew.