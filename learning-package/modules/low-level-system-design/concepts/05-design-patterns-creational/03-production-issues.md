# Production Issues - design patterns creational

## Issue P1 - Constructor Explosion
Symptoms: dozens of overloaded constructors and caller confusion.
Tasks: introduce builder with validation.

## Issue P2 - Wrong Factory Routing
Symptoms: incorrect implementation instantiated in one region.
Tasks: harden factory selection and add config validation.

## Issue P3 - Costly Re-Initialization
Symptoms: expensive object recreated per request.
Tasks: define lifecycle caching strategy.

## Issue P4 - Unsafe Singleton State
Symptoms: race conditions from mutable singleton fields.
Tasks: redesign singleton to immutable/stateless or scoped object.

## Issue P5 - Clone Bug
Symptoms: prototype copy shares mutable internals causing data leak.
Tasks: implement correct deep copy semantics.

## Issue P6 - Extension Regression
Symptoms: adding new type requires editing many switch statements.
Tasks: registry/factory extension point.

## Issue P7 - Test Fragility
Symptoms: object creation hard to mock and isolate.
Tasks: creation port and deterministic test wiring.

## Issue P8 - Rollout Failure
Symptoms: new creation path causes runtime config mismatch.
Tasks: staged rollout and fallback creation policy.

## Exit Criteria
- Correct creation routing
- Safe lifecycle management
- Extensible type onboarding
- Predictable tests
