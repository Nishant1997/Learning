# Guided Exercises

Use this progression to build depth.

## Exercise 1: Wallet Transfer

Focus:
- Validation and error modeling.
- Idempotent transfer API.
- Invariant: total debits and credits are balanced.

Deliverables:
- Class diagram.
- Transfer sequence.
- Error result types.

## Exercise 2: Parking Allocation

Focus:
- Allocation strategy abstraction.
- Spot eligibility rules.
- Extension point for premium members.

Deliverables:
- Strategy interface and two implementations.
- Unit tests for allocation policy.

## Exercise 3: Ticket Booking with Seat Lock

Focus:
- State transitions.
- Lock expiration and conflict handling.
- Concurrency correctness under simultaneous booking.

Deliverables:
- State model.
- Lock manager API.
- Race-condition test scenario.

## Exercise 4: Notification Engine

Focus:
- Channel adapters.
- Retry and fallback policies.
- Failure isolation and observability hooks.

Deliverables:
- Adapter interfaces.
- Retry policy object.
- Delivery result model.
