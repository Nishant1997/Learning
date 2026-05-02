# Mocking vs Stubbing

## Core Distinction

- Stubbing defines collaborator behavior.
- Mock verification validates interactions.

## Practical Rule
Use stubbing to control test input space and verification only when interaction itself is behaviorally relevant.

## Interview Checkpoints

1. When is verification overused?
2. Why can excessive mocking hide design smells?
3. What is a better alternative for simple dependencies?
