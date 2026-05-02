# Production Issues - access pattern first design

## P1 to P8 Scenarios
- P1: data integrity drift from mismatched write paths
- P2: query latency spike after feature launch
- P3: duplicate rows from client retries
- P4: partial commit across services
- P5: unauthorized read path exposed
- P6: breaking schema change for old clients
- P7: no visibility into slow query root cause
- P8: incident recurs after patch
