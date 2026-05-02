# Distributed Cache

## Goal
Reduce database read load and improve p99 latency.

## Core Design
- Cache-aside pattern with Redis cluster.
- TTL + jitter to prevent synchronized expiry.
- Dogpile protection with request coalescing.

## Data Model
- Key namespace per domain (`user:{id}`, `product:{id}`).

## Scaling Notes
- Hot key mitigation via replication/local cache.
- Monitor hit rate, evictions, memory fragmentation.