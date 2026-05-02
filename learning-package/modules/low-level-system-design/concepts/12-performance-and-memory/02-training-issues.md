# Training Issues - performance and memory

## Purpose
Develop performance-aware LLD decisions without sacrificing maintainability.

## Level 1
### Issue 1.1 Hot Path Identification
Map critical path and expected latency budget for API call.

### Issue 1.2 Complexity Review
Analyze time complexity of candidate data structures.

## Level 2
### Issue 2.1 Allocation Control
Refactor to reduce avoidable object churn.

### Issue 2.2 Caching Decision
Design cache boundary and invalidation strategy.

## Level 3
### Issue 3.1 Throughput Scaling
Design batching/backpressure for write-heavy flow.

### Issue 3.2 Memory Safety
Prevent unbounded growth in in-memory collections.

## Level 4
### Issue 4.1 Profile-driven Refactor
Use profiling findings to redesign one bottleneck.

### Issue 4.2 Tradeoff Defense
Compare readability vs raw speed alternatives.

## Level 5
### Issue 5.1 Interview Drill
Design low-latency pricing pipeline with extensibility constraints.

## Output Required
- Bottleneck hypothesis
- Design changes
- Complexity/memory impact
- Validation metrics
