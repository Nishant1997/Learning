# Developer Questions: 05 json processing problem set

## Context and Constraints
1. What are the non-negotiable constraints (latency, compatibility, throughput, compliance)?
2. Which existing clients or consumers can break if contracts change?
3. What failure modes are most likely in production for this kit?

## Problem-Specific Questions

### Problem 1: Tolerant Parsing With Unknown Fields
1. What assumptions must be explicit before implementation?
2. Which exact library methods or annotations are required?
3. What compatibility and rollout guardrails are required?
4. Which negative-path test proves this part is robust?

### Problem 2: Money Precision Safety
1. What assumptions must be explicit before implementation?
2. Which exact library methods or annotations are required?
3. What compatibility and rollout guardrails are required?
4. Which negative-path test proves this part is robust?

### Problem 3: Partial Update (PATCH-like)
1. What assumptions must be explicit before implementation?
2. Which exact library methods or annotations are required?
3. What compatibility and rollout guardrails are required?
4. Which negative-path test proves this part is robust?

### Problem 4: Large Payload Processing
1. What assumptions must be explicit before implementation?
2. Which exact library methods or annotations are required?
3. What compatibility and rollout guardrails are required?
4. Which negative-path test proves this part is robust?

## Validation and Operability
1. Which metrics, traces, and logs prove health after release?
2. What alert thresholds or SLO checks should be added?
3. What rollback trigger should stop or reverse rollout?
