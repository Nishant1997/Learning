# Problem: Canary Deployment with Automatic Rollback

**Category:** Deployment | **Difficulty:** Medium

## Problem Statement
You deploy a new service version. Need canary rollout with automatic rollback if error rate or latency regresses.

## Constraints
- 30k rps
- Rollout must complete in <30 minutes
- Error budget strict: rollback if p95 latency +20% or 5xx >1%

## Topics It Touches
- Progressive delivery
- SLO-based rollout gates
- Incident mitigation

## Concepts & Algorithms
- Traffic shifting 1% → 5% → 20% → 100%
- Statistical guardrail checks
- Automated rollback policy

## Solution Approach
1. Deploy canary with small traffic slice
2. Evaluate metrics windows at each step
3. Promote if healthy; rollback if threshold exceeded
4. Preserve audit trail of decision points

## Follow-up Questions
1. How to separate canary signal from external incidents?
2. What metrics are most reliable early indicators?
