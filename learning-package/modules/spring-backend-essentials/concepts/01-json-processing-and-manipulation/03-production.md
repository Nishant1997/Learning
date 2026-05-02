# JSON Processing and Manipulation - Production

## Production Scenario 1: Backward-Compatible Field Addition
A mobile app on old version crashes after backend adds `role`.

### Fix Strategy
1. Keep additive change only.
2. Support alias/fallback values.
3. Run provider-consumer compatibility tests.

## Production Scenario 2: Precision Incident
Payment amount `19.99` becomes `19.989999...`.

### Fix Strategy
1. Replace all money `double` with `BigDecimal`.
2. Validate scale/rounding policy.
3. Add contract tests for monetary fields.

## Production Scenario 3: Huge Payload OOM
Bulk endpoint receives 20MB JSON arrays and service OOMs.

### Fix Strategy
1. Switch from full binding to streaming parser for large batch endpoints.
2. Process chunks incrementally.
3. Enforce payload size limits.

## Operational Checklist
- ObjectMapper configuration is centralized and reviewed.
- Contract tests run in CI for old + new clients.
- JSON parse failures are metered and alertable.
- Sensitive fields are masked before logging.
