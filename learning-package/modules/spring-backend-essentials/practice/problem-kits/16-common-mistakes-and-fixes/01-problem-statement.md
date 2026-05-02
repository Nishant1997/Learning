# Common Mistakes and Fixes

## Mistake 1: Picking Libraries by Trend
Fix:
- Choose by constraints, team maturity, and operational cost.

## Mistake 2: No Compatibility Plan
Fix:
- Define additive changes, deprecation windows, and contract tests.

## Mistake 3: Retry Everywhere
Fix:
- Retry only idempotent operations; add jitter and caps.

## Mistake 4: Metrics Without Action
Fix:
- Define thresholds and runbooks for each critical metric.

## Mistake 5: Tests Too Mock-heavy
Fix:
- Add Testcontainers for critical integration paths.

## Mistake 6: Migration as Afterthought
Fix:
- Use migration-first rollout with backward-compatible schema changes.
