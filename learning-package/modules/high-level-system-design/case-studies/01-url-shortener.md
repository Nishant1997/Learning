# URL Shortener

## Goal
Generate short, unique links with high read throughput and low redirect latency.

## Core Design
- Write path: create short code -> persist mapping.
- Read path: resolve code -> redirect target URL.
- Cache hot mappings in Redis.

## Data Model
- `short_code` (PK), `long_url`, `created_at`, `expires_at`, `owner_id`.

## APIs
- `POST /shorten`
- `GET /{shortCode}`

## Scaling Notes
- Read-heavy; use CDN + edge caching.
- Avoid collisions with base62 + sequence/hash.
- Add abuse controls for malicious URLs.