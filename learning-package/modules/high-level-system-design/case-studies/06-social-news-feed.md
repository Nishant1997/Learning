# Social News Feed

## Goal
Generate personalized timeline at low latency for large follower graphs.

## Core Design
- Hybrid fan-out model:
  - push for regular users
  - pull for celebrity accounts
- Feed cache in Redis sorted sets.

## Data Model
- Follow graph, post metadata, feed entries.

## Scaling Notes
- Handle hot users and bursts.
- De-duplicate reposts.
- Rank with freshness + relevance signals.