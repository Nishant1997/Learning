# Practice Problems: JSON and Response Contracts

## Problem 1: Backward-Compatible Field Addition
Your response adds `role` field and old clients crash on unknown properties.

Tasks:
1. Design tolerant reader strategy.
2. Define server-side rollout plan.
3. Add compatibility tests.

## Problem 2: Money Precision Bug
Payment amount serialized as floating-point and rounding mismatch appears.

Tasks:
1. Fix contract type and serialization rules.
2. Add validation constraints.
3. Prevent regression via tests.

## Problem 3: Error Envelope Standardization
Different services return inconsistent error JSON.

Tasks:
1. Define a standard error model.
2. Add requestId/correlationId.
3. Map framework exceptions to stable error codes.

## Problem 4: Unknown Enum Value Handling
Client fails when server introduces new enum status.

Tasks:
1. Design unknown enum fallback behavior.
2. Update API docs and contract tests.
3. Prevent silent semantic corruption.
