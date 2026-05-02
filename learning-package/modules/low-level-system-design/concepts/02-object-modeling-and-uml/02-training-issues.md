# Training Issues - object modeling and uml

## Purpose
Build mastery in modeling entities, value objects, and relationships with clear communication artifacts.

## How To Use
1. Start with domain language.
2. Write entity/value-object decisions.
3. Add class and sequence diagrams.
4. Validate invariants and aggregate boundaries.

## Required Output Per Issue
- Glossary of domain terms
- Class model
- Sequence flow
- Aggregate boundary rationale
- Invariant list
- Test considerations

## Level 1
### Issue 1.1 Entity vs Value Object
Model a billing domain and justify each classification.

### Issue 1.2 UML Clarity
Create class and sequence diagrams for payment capture.

## Level 2
### Issue 2.1 Aggregate Boundary
Design order aggregate with item updates and status transitions.

### Issue 2.2 Mapping Evolution
Add a new field set without breaking existing model semantics.

## Level 3
### Issue 3.1 Illegal State Prevention
Refactor model so invalid transitions are unrepresentable.

### Issue 3.2 Model Under Concurrency
Define safe object mutation under concurrent commands.

## Level 4
### Issue 4.1 Over-Modeling Cleanup
Simplify a bloated object graph while preserving behavior.

### Issue 4.2 Under-Modeling Cleanup
Refactor an anemic model to enforce core rules.

## Level 5
### Issue 5.1 Timed Communication Drill
Explain complete model + sequence in 12 minutes as in interview whiteboarding.

## Scoring Rubric
- Model correctness
- Diagram readability
- Boundary quality
- Invariant placement
- Evolution readiness
- Communication

## Common Mistakes
- Treating all classes as entities
- Mutable value objects
- UML that does not match runtime behavior
