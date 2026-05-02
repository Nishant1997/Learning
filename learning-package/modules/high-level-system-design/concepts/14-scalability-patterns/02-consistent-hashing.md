# Consistent Hashing

## What
Consistent hashing maps keys and nodes onto a logical ring so node changes remap only a small subset of keys.

## Why
Modulo hashing (`hash(key) % N`) remaps most keys when N changes, causing cache miss storms and rebalance spikes.

## How
```text
Ring: 0 ... 2^32-1
- Place nodes on ring (with virtual nodes)
- Hash key and walk clockwise to next node
```

## Core Rules
- Use virtual nodes for even distribution.
- Keep replication factor > 1 for resilience.
- Rebalance gradually to avoid hotspots.

## Build From Scratch (Java)
```java
TreeMap<Long, String> ring = new TreeMap<>();
// add N virtual nodes per physical node
// route key to ceilingEntry(hash(key)); wrap to firstEntry()
```

## Where Used
- Redis Cluster (slot-based cousin of ring partitioning)
- Cassandra
- Distributed caches and sharded services

## Failure Modes
- Too few virtual nodes -> skew.
- Hot keys -> one node overload.
- Fast rebalance -> cache churn.

## Interview Q&A
Q: Why consistent hashing over modulo?
A: Stable mapping under membership changes; only ~1/N keys move when adding/removing one node.