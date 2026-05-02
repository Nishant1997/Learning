# High-Level System Design Module

## Goal
Design internet-scale systems with explicit tradeoffs in availability, latency, and cost.
Every concept file answers: **What · When · Why · How · Services · Build-from-scratch · Edge cases · Interview Q&A · Anti-patterns.**

## Depth Ladder

1. Foundation: networking, APIs, load balancing, caching, databases.
2. Intermediate: consistency, storage, search, messaging, microservices.
3. Advanced: reliability patterns, scalability patterns, observability, security.
4. Interview: structured communication, tradeoffs, case studies.

## Concept Folders (learn in order)

| # | Folder | Topics |
|---|--------|--------|
| 01 | `01-networking-fundamentals/` | DNS, TCP/UDP, HTTP/1.1-3, TLS, WebSockets |
| 02 | `02-api-design/` | REST, GraphQL, gRPC, versioning, pagination, rate limiting |
| 03 | `03-load-balancing/` | L4/L7, algorithms, health checks, consistent hashing |
| 04 | `04-api-gateway/` | Routing, auth, throttling, BFF pattern |
| 05 | `05-cdn-and-edge/` | Push/pull CDN, cache invalidation, edge computing |
| 06 | `06-caching/` | Strategies (aside/through/behind), Redis deep dive |
| 07 | `07-databases/` | SQL vs NoSQL, replication, sharding, indexing, transactions |
| 08 | `08-consistency-and-cap/` | CAP theorem, consistency models, consensus |
| 09 | `09-storage-systems/` | Block, object, file storage; hot/warm/cold tiers |
| 10 | `10-search-systems/` | Inverted index, Elasticsearch, full-text, autocomplete |
| 11 | `11-messaging-and-streaming/` | Queues vs streams, Kafka deep dive, event-driven patterns |
| 12 | `12-microservices/` | Decomposition, inter-service comms, service mesh |
| 13 | `13-reliability-patterns/` | Circuit breaker, retry, bulkhead, SLO/SLA/SLI |
| 14 | `14-scalability-patterns/` | Horizontal scaling, consistent hashing, fan-out, hot partitions |
| 15 | `15-observability/` | Metrics, logging, tracing, alerting, dashboards |
| 16 | `16-security-architecture/` | OAuth2/JWT, API security, secrets, DDoS, zero-trust |

## Per-File Format (consistent across all files)

1. **What it is and the problem it solves** — plain English, why it exists
2. **How it works** — mechanics, ASCII/Mermaid architecture diagrams
3. **Available as a managed service** — AWS / GCP / Azure / open-source options
4. **How to build from scratch** — pseudocode or real code for the core mechanism
5. **Edge cases and failure modes** — what breaks, how it breaks, how to defend
6. **Interview tradeoff Q&A** — 4–6 real interview questions with model answers
7. **When NOT to use this** — common over-engineering traps

## Sections

- `concepts/` — 16 topic folders, each self-contained
- `case-studies/` — end-to-end system designs (URL shortener, rate limiter, etc.)
- `practice/` — timed interview simulations and mock reviews
