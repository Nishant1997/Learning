# Performance and Memory Design Basics

## 1. What It Is and Why It Matters

LLD decisions directly impact latency, throughput, memory usage, and GC pressure.

## 2. How It Works

Performance dimensions:
- Time complexity per hot path.
- Allocation rate and object lifetime.
- I/O boundaries and batching strategy.

Memory principles:
- Use primitive collections where useful.
- Reuse objects in tight loops when safe.
- Avoid unnecessary boxing and copies.

## 3. Common Approaches

- Cache frequently used read models.
- Batch writes to reduce I/O overhead.
- Profile first; optimize verified bottlenecks only.

## 4. Build From Scratch (Java Sketch)

```java
public final class UserLookupCache {
    private final Map<UserId, UserProfile> cache = new ConcurrentHashMap<>();
    private final UserProfileRepository repository;

    public UserProfile get(UserId id) {
        return cache.computeIfAbsent(id, repository::loadById);
    }
}
```

## 5. Edge Cases and Failure Modes

- Premature optimization introducing complexity.
- Memory leaks via unbounded in-memory caches.
- Large object graphs serialized repeatedly.

## 6. Interview Tradeoff Q and A

Q: Why might an optimization hurt design quality?
A: It can increase coupling and reduce maintainability for negligible real-world gain.

## 7. When Not To Use

- Avoid caching when data volatility and staleness risk outweigh performance gains.
