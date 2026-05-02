# Solution: 16 common mistakes and fixes

## Architecture and Library Choices
1. Define request and response models with compatibility strategy first.
2. Select libraries by failure mode and operability.
3. Add resilience and observability at dependency boundaries.
4. Add rollout and rollback criteria before production release.

## Per-Problem Solution Framework

### Mistake 1: Picking Libraries by Trend
- Implementation plan: contract shape, core flow, edge-case behavior.
- Library details: exact methods, annotations, and key config.
- Safety: compatibility plus idempotency/retry/timeout handling where relevant.
- Verification: one positive-path, one failure-path, one compatibility test.

### Mistake 2: No Compatibility Plan
- Implementation plan: contract shape, core flow, edge-case behavior.
- Library details: exact methods, annotations, and key config.
- Safety: compatibility plus idempotency/retry/timeout handling where relevant.
- Verification: one positive-path, one failure-path, one compatibility test.

### Mistake 3: Retry Everywhere
- Implementation plan: contract shape, core flow, edge-case behavior.
- Library details: exact methods, annotations, and key config.
- Safety: compatibility plus idempotency/retry/timeout handling where relevant.
- Verification: one positive-path, one failure-path, one compatibility test.

### Mistake 4: Metrics Without Action
- Implementation plan: contract shape, core flow, edge-case behavior.
- Library details: exact methods, annotations, and key config.
- Safety: compatibility plus idempotency/retry/timeout handling where relevant.
- Verification: one positive-path, one failure-path, one compatibility test.

### Mistake 5: Tests Too Mock-heavy
- Implementation plan: contract shape, core flow, edge-case behavior.
- Library details: exact methods, annotations, and key config.
- Safety: compatibility plus idempotency/retry/timeout handling where relevant.
- Verification: one positive-path, one failure-path, one compatibility test.

### Mistake 6: Migration as Afterthought
- Implementation plan: contract shape, core flow, edge-case behavior.
- Library details: exact methods, annotations, and key config.
- Safety: compatibility plus idempotency/retry/timeout handling where relevant.
- Verification: one positive-path, one failure-path, one compatibility test.

## Minimal Coding Skeleton
```java
@Service
public class KitSolutionService {
    public Result solve(Request request) {
        // Validate assumptions and constraints
        // Execute business logic
        // Map failures to stable response contract
        // Emit metrics and tracing
        return new Result("ok");
    }
}

record Request(String input) {}
record Result(String status) {}
```

## Done Criteria
- Covers all statement sections with explicit assumptions.
- Includes compatibility and rollout notes for risky changes.
- Includes at least one failure-path and observability validation test.
