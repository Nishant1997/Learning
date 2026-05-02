# API Response Modeling and Handling - Production

## Production Scenario 1: Contract Drift
Different endpoints return different error structures.

### Fix
1. Centralize exception mapping in one advice class.
2. Enforce shared error DTO.
3. Add CI contract snapshot tests.

## Production Scenario 2: Client Break Due to Field Change
Backend renames `fullName` to `name` and old clients fail.

### Fix
1. Keep old field with deprecation window.
2. Add new field in parallel.
3. Publish migration notice and timeline.

## Production Scenario 3: Pagination Confusion
One endpoint returns `page/size`, another returns `offset/limit`, clients misuse both.

### Fix
1. Standardize pagination metadata format.
2. Version endpoints where needed.
3. Document in OpenAPI and add examples.

## Production Checklist
- Every endpoint has documented response examples.
- Error code taxonomy is stable and owned.
- Response contracts are consumer-tested.
- All responses carry correlation metadata.
