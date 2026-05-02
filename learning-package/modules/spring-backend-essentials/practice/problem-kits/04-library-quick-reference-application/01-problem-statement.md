# Practice Problems: Library Quick Reference Application

## Goal
Apply method-level library knowledge to realistic backend tasks.

## Problem 1: Contract-Safe JSON Upgrade
You need to add two optional fields to a response without breaking old clients.

Required in your answer:
1. Jackson methods/annotations used
2. Compatibility strategy
3. Test cases for old and new payloads

## Problem 2: Resilient Downstream Call
A provider is flaky and occasionally slow.

Required in your answer:
1. Resilience4j annotations and key config
2. Fallback design
3. Metrics you will expose

## Problem 3: Migration + Deploy Safety
You must add DB column and deploy safely.

Required in your answer:
1. Flyway migration sequence
2. Backward-compatible rollout plan
3. Validation in Testcontainers

## Problem 4: API Debuggability
Current incidents take too long to root-cause.

Required in your answer:
1. Micrometer metric names/tags
2. One OTel custom span placement
3. Structured log fields to add

## Submission Rubric
- Method-level correctness
- Operational soundness
- Backward compatibility
- Testability and observability
