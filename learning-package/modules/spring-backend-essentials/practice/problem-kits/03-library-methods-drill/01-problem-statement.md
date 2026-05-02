# Practice Problems: Library Methods Drill (Hands-On)

## Goal
Move from library awareness to method-level confidence.

## Problem 1: Jackson DTO Evolution Drill
Given an old payload and a new payload, write parsing rules that keep both working.

Must include:
- Methods: `readValue`, `writeValueAsString`
- Annotations: `@JsonAlias`, `@JsonIgnoreProperties`
- Handling unknown fields and null defaults

## Problem 2: Validation Drill
Design request DTO constraints for user signup and payment endpoints.

Must include:
- `@NotBlank`, `@Email`, `@Size`, `@Pattern`, `@Positive`
- `@Valid` controller usage
- Error response mapping strategy

## Problem 3: Resilience4j Drill
Design downstream call protection policy with explicit thresholds.

Must include:
- `@CircuitBreaker`, `@Retry`, `@TimeLimiter`
- Fallback method signature
- Retry exceptions allow-list and deny-list

## Problem 4: Micrometer + OTel Drill
Define the minimum metrics and traces for an order API.

Must include:
- Counter names and tags
- Timer usage for p95/p99 latency
- One custom span around downstream dependency

## Submission Template
1. Assumptions
2. Chosen methods/annotations
3. Why these methods
4. Failure handling
5. Test plan
