# Production Issues - normalization and denormalization

## P1 to P8 Scenarios
- P1: inconsistent duplicated fields after updates
- P2: expensive joins under scale
- P3: duplicate projection rows on replay
- P4: partial projection rebuild failure
- P5: leakage through denormalized sensitive columns
- P6: contract break due to column split/merge
- P7: no metric for projection lag
- P8: denormalization drift returns after fix
