# Failure and Recovery Scenarios

Run tabletop design drills for these situations.

## Scenario 1: Duplicate Payment Request

Risk:
- Client retries after timeout, server processes twice.

Design response:
- Idempotency key per operation.
- Store key with operation outcome.
- Return prior result on duplicate.

## Scenario 2: Seat Booking Race Condition

Risk:
- Two users lock or book same seat concurrently.

Design response:
- Versioned seat lock with expiry.
- Atomic compare-and-set update.
- Deterministic conflict result for loser.

## Scenario 3: Notification Provider Outage

Risk:
- External provider unavailable causes backlog and user impact.

Design response:
- Retry with bounded exponential backoff.
- Dead-letter path for exhausted attempts.
- Alternate channel fallback for critical notifications.

## Scenario 4: Stale Cache Causing Wrong Decisions

Risk:
- Business logic uses old data and violates policy.

Design response:
- Separate read cache from write consistency boundaries.
- Critical decisions query source of truth.
- Cache invalidation on state-changing events.

## Scenario 5: Authorization Gap in Internal API

Risk:
- Internal endpoint assumes trusted caller and skips checks.

Design response:
- Enforce authorization in use-case layer.
- Service identity checks between internal services.
- Security tests for privilege escalation paths.
