# Stateless Services and Session Strategy

## What
A stateless service does not keep user/session state in local memory between requests.

## Why
Statelessness enables easy horizontal scaling, safer rolling deploys, and simpler failure recovery.

## How
- Keep auth in short-lived JWT access tokens.
- Externalize mutable session state to Redis if required.
- Avoid sticky sessions unless unavoidable.

```text
Client -> LB -> Any service instance
State source: JWT + Redis + DB
```

## Build From Scratch
- Use Spring Security JWT resource server for token validation.
- If server sessions are needed, use Spring Session + Redis.
- Add token refresh flow and revoke refresh tokens on logout.

## Decision Guide
- Pure API backend: JWT + no server session.
- Legacy web session: Redis-backed session store.
- Real-time sockets: external pub/sub for multi-node fan-out.

## Failure Modes
- Token theft -> short TTL + refresh rotation.
- Redis outage -> degraded session features.
- Sticky-session drift -> user inconsistency during failover.

## Interview Q&A
Q: Why is stateless preferred for microservices?
A: Any instance can handle any request, making scale and resilience much easier.