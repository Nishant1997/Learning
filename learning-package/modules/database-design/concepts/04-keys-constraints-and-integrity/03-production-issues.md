# Production Issues - keys constraints and integrity

## P1 to P8 Scenarios
- P1: duplicate business IDs in production
- P2: lookup latency from poorly chosen key design
- P3: retry storms trigger unique conflicts
- P4: partial writes violate referential integrity
- P5: missing row-level access constraint path
- P6: key migration breaks consumer assumptions
- P7: weak monitoring for integrity violations
- P8: duplicate-key issue recurs after patch
