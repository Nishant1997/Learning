# Training Issues - solid principles

## Purpose
Apply SOLID as practical design heuristics, not as forced abstraction rules.

## Level 1
### Issue 1.1 SRP in Practice
Split a monolithic invoice service into cohesive responsibilities.

### Issue 1.2 Interface Segregation
Refactor a fat interface into use-case specific contracts.

## Level 2
### Issue 2.1 OCP Extension
Add a new discount type without editing stable checkout logic.

### Issue 2.2 DIP Boundary
Replace direct SDK dependency with a port and adapter.

## Level 3
### Issue 3.1 LSP Contract Tests
Given multiple implementations, design contract tests to enforce substitution safety.

### Issue 3.2 Abstraction Cost Review
Identify where abstractions are overused and simplify safely.

## Level 4
### Issue 4.1 Legacy Refactor
Introduce SOLID improvements incrementally in legacy code with minimal risk.

### Issue 4.2 Testability Gains
Show measurable test simplification after applying DIP and ISP.

## Level 5
### Issue 5.1 Tradeoff Defense
Debate two designs: fewer abstractions vs extension-ready architecture.

## Required Output
- Before/after class map
- Change scenarios
- Contract definitions
- Test strategy
- Tradeoff analysis

## Common Mistakes
- Interface-per-class without real variation
- Ignoring behavior contracts in inheritance
- Over-engineering simple modules
