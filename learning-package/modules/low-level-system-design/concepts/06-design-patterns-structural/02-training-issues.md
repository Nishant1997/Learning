# Training Issues - design patterns structural

## Purpose
Build skill in composing objects to adapt boundaries and add behavior safely.

## Level 1
### Issue 1.1 Adapter Baseline
Wrap a third-party payment SDK with incompatible API shape.

### Issue 1.2 Decorator Baseline
Add metrics around notifier calls without changing core notifier.

## Level 2
### Issue 2.1 Facade Scope
Design facade for checkout flow and avoid creating god facade.

### Issue 2.2 Proxy Boundary
Add access control proxy for expensive document generation.

## Level 3
### Issue 3.1 Composite Design
Model hierarchical folder/permission structure.

### Issue 3.2 Cross-Cutting Chain
Compose logging + retry + rate-limit decorators safely.

## Level 4
### Issue 4.1 Boundary Leak Refactor
Prevent adapter internals from leaking to domain model.

### Issue 4.2 Debuggability
Improve observability for deep decorator chains.

## Level 5
### Issue 5.1 Interview Drill
Choose between adapter/decorator/facade for one realistic scenario.

## Output Required
- Pattern fit reasoning
- Composition diagram
- Failure handling behavior
- Testing strategy
