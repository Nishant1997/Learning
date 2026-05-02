# Problem: Cache Invalidation at Scale (50+ Microservices)

**Real Scenario:** Distributed microservices with inter-service caching

## Problem Statement

You have 50 microservices in a mesh, each caching data from 3-5 other services with 5-minute TTL. When a service updates its data, all cached copies across the mesh become stale.

Example:
```
Service A (User Data)
    ↓ (cached by B, C, D)
Service B, C, D read from cache
    ↓
User data updated in A
    ↓ (but B, C, D still have old cache!)
    Stale data served until TTL expires (10+ seconds of inconsistency)
```

When data is updated, design a notification system so dependent services invalidate caches immediately.

## Constraints

- 50 services, unpredictable dependencies
- Cache hits/misses must be tracked
- Network failures possible: notification must be retried
- Total latency budget for invalidation: < 100ms
- Consistency requirement: strong consistency for critical paths, eventual OK for analytics

## Topics It Touches

- Distributed systems
- Message queues (pub-sub)
- Cache coherence protocols
- Availability vs consistency

## Concepts & Algorithms

- **Publish-Subscribe Pattern**: Service A publishes updates via Kafka/Redis
- **Fanout Problem**: One update triggers notifications to 50 subscribers
- **Eventual Consistency**: Distributed consensus is expensive
- **Dependency Graph**: Map which services depend on which data
- **Bloom Filters**: Efficient "has this been invalidated?" checks

## Solution Approach

**Option 1: Synchronous Invalidation (Strong Consistency)**

```
Service A updates data
  → Calls invalidation API on B, C, D
  → Waits for all acks
  → Returns success to client
```

**Pros:** Guaranteed consistency  
**Cons:** Latency, cascading failures (if C is down, whole update fails)

**Option 2: Asynchronous via Pub-Sub (Eventual Consistency)**

```
Service A:
  1. Update data in DB
  2. Publish event to Kafka: "UserData_1234_Updated"
  
Services B, C, D:
  - Listen on Kafka topic
  - Receive event
  - Invalidate local cache for user_1234
  - Async, no ACK to A
```

**Pros:** Fast, resilient, scales  
**Cons:** Temporary stale reads (100ms - 1s)

**Option 3: Hybrid (Recommended)**

```
Critical services (Payment): Sync invalidation
Analytics services: Async via Pub-Sub
```

## Complexity Analysis

| Approach | Latency | Consistency | Scalability |
|----------|---------|-------------|-------------|
| Sync | O(n) ~50ms | Strong | Poor |
| Async | O(log k) ~5ms | Eventual | Excellent |
| Hybrid | Mixed | Tunable | Good |

## Key Insights

- **Fanout problem critical**: 1 update → 50 notifications
- **Timeout/retry strategy essential**: Kafka brokers go down
- **Cache versioning**: Track invalidation version numbers to fix out-of-order messages

## Common Mistakes

1. Synchronous everywhere: Cascading failures
2. No retry logic: Lost notifications → permanent staleness
3. Tight coupling: Dependency on exact service list
4. No monitoring: Stale cache silently spreading

## Real World Story

- **Netflix**: Had cache coherence bug where personalization service cached stale user preferences
- **Impact**: Users saw recommendations for deleted profiles (~1% of queries)
- **Fix**: Moved to async pub-sub with version tracking

## Follow-up Questions

1. How to handle network partition (part of mesh unreachable)?
2. What if invalidation event arrives AFTER new write?
3. How to detect which caches are stale (monitoring)?
4. Design dashboard to visualize cache propagation delays?
