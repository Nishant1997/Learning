# Production Issues - persistence and repositories

## Issue P1 - ORM Leak Regression
Symptoms: domain behavior changes after ORM config tweaks.
Tasks: isolate persistence concerns.

## Issue P2 - Lost Updates
Symptoms: concurrent updates overwrite each other.
Tasks: introduce version checks/locking.

## Issue P3 - Long Transaction Contention
Symptoms: lock waits spike due oversized transaction scope.
Tasks: redesign transaction boundaries.

## Issue P4 - Read Staleness Confusion
Symptoms: users see stale data after successful write.
Tasks: define consistency expectations and read model policy.

## Issue P5 - Outbox Gap
Symptoms: DB write succeeds but event not published.
Tasks: reliable outbox and replay process.

## Issue P6 - Migration Break
Symptoms: schema rollout breaks old repository assumptions.
Tasks: backward-compatible migration phases.

## Issue P7 - N+1 Latency Spike
Symptoms: repository path causes query explosion.
Tasks: query plan redesign and fetch boundaries.

## Issue P8 - Recovery Verification
Symptoms: patched persistence path still unstable.
Tasks: transactional and repository-level health checks.

## Exit Criteria
- Domain insulated from persistence details
- Update conflicts controlled
- Reliable write-to-event pipeline
