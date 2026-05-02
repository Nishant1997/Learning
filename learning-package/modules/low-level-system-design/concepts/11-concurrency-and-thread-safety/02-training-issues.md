# Training Issues - concurrency and thread safety

## Purpose
Build confidence in designing thread-safe object interactions under concurrent load.

## Level 1
### Issue 1.1 Shared State Audit
Identify shared mutable state in inventory reservation module.

### Issue 1.2 Lock Baseline
Design minimal critical section with deterministic lock order.

## Level 2
### Issue 2.1 Atomic vs Lock
Choose between atomic structures and explicit locking with rationale.

### Issue 2.2 Thread Pool Boundaries
Design bounded executor strategy for background tasks.

## Level 3
### Issue 3.1 Race Reproduction
Model a race condition and produce deterministic test to catch it.

### Issue 3.2 Deadlock Prevention
Refactor lock acquisition sequence to avoid deadlock risk.

## Level 4
### Issue 4.1 Contention Optimization
Reduce lock contention without violating correctness.

### Issue 4.2 Visibility Rules
Ensure memory visibility guarantees for state flags/config.

## Level 5
### Issue 5.1 Interview Drill
Design thread-safe booking lock manager under high contention.

## Output Required
- Concurrency model
- Correctness proof sketch
- Performance tradeoffs
- Test plan
