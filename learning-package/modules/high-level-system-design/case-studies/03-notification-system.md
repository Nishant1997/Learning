# Notification System

## Goal
Deliver email/SMS/push notifications reliably with preferences and retries.

## Core Design
- Event ingestion -> queue -> channel workers.
- Template rendering service.
- Provider adapters (SES/Twilio/FCM).
- DLQ for failed deliveries.

## Data Model
- Notification request, delivery attempts, user preferences.

## Scaling Notes
- Idempotency keys for dedupe.
- Per-provider rate limits.
- Fan-out by topic for broadcast campaigns.