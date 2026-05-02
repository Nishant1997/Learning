# Ride Sharing

## Goal
Match riders and drivers in real time with ETA and surge pricing.

## Core Design
- Rider requests enter matching service.
- Geo-index nearby drivers.
- Dispatch + acceptance workflow with timeout.

## Data Model
- Driver location stream, trip state machine, pricing events.

## Scaling Notes
- Location ingestion via stream partitions by geo-cell.
- Idempotent trip state transitions.
- Handle hotspot downtown zones.