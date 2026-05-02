# Training Issues - partitioning and sharding

- Foundation: pick partition key for write-heavy workload.
- Extensibility: handle tenant growth without full re-shard.
- Correctness: keep uniqueness and ordering semantics.
- Quality: detect and mitigate hot partitions.
- Interview: defend shard-key and rebalance strategy.
