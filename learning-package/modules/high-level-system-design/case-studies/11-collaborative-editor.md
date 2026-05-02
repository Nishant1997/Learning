# Collaborative Editor (Google Docs style)

## Goal
Enable low-latency multi-user editing with conflict resolution.

## Core Design
- WebSocket sessions for real-time ops.
- OT (Operational Transform) or CRDT for conflict handling.
- Persistent operation log + snapshots.

## Data Model
- Document state, operation history, presence metadata.

## Scaling Notes
- Partition by document ID.
- Sticky routing or shared pub/sub for fan-out.
- Reconnect and catch-up protocol.