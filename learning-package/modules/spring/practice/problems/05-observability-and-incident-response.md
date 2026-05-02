# Problem Set 05: Observability and Incident Response

## Problem 1: Missing Correlation Across Services
Logs cannot be connected across a multi-service request path.

Tasks:
1. Define correlation id propagation strategy.
2. Define log schema fields for incident reconstruction.
3. Define one dashboard view for cross-service latency.

## Problem 2: Alert Noise and Blind Spots
Team receives many alerts but misses real user-impacting issues.

Tasks:
1. Define SLO-aligned alert set.
2. Remove noisy signals and justify removals.
3. Define runbook links for each retained alert.

## Problem 3: Slow Incident Triage
Root cause takes hours due to disconnected telemetry.

Tasks:
1. Define golden-signal metrics and tag strategy.
2. Define trace spans at dependency boundaries.
3. Define triage workflow from alert to fix.
