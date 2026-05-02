# Training Issues - design patterns creational

## Purpose
Practice selecting and applying creational patterns based on real change scenarios.

## Level 1
### Issue 1.1 Factory Baseline
Design object creation for multi-format report exporters.
Constraints: caller must not know concrete implementations.

### Issue 1.2 Builder Safety
Design a builder for immutable configuration object with required/optional fields.

## Level 2
### Issue 2.1 Abstract Factory Use Case
Support environment-specific object families (dev/stage/prod).

### Issue 2.2 Prototype Decision
Model cloning strategy and deep vs shallow copy implications.

## Level 3
### Issue 3.1 Lifecycle Ownership
Define who owns object creation, caching, and disposal.

### Issue 3.2 Thread-Safe Creation
Handle concurrent object creation without duplicate heavy initialization.

## Level 4
### Issue 4.1 Singleton Audit
Refactor unsafe singleton with hidden mutable state.

### Issue 4.2 DI Integration
Map manual factories to DI container-friendly design.

## Level 5
### Issue 5.1 Interview Tradeoff
Defend when to use builder/factory vs plain constructors.

## Output Required
- Pattern choice rationale
- Construction flow
- Test strategy
- Extension plan

## Common Mistakes
- Using patterns by default
- Singleton overuse
- Builder without validation
