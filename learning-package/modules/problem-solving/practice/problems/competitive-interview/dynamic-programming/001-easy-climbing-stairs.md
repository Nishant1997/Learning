# Problem: Climbing Stairs

**Category:** Dynamic Programming | **Difficulty:** Easy

## Problem Statement

You are climbing a staircase with `n` steps. You can climb 1 or 2 steps at a time. How many distinct ways can you climb to the top?

```
Input: n = 2
Output: 2
Explanation: 1 step + 1 step, or 2 steps

Input: n = 3
Output: 3
Explanation: 1+1+1, 1+2, 2+1
```

## Constraints
- 1 <= n <= 45

## Topics It Touches
- Dynamic programming
- Fibonacci pattern
- Base cases

## Concepts & Algorithms
- **Recurrence relation**: ways(n) = ways(n-1) + ways(n-2)
- **Memoization**: Cache computed results
- **Iteration**: Build up from base cases

## Solution Approach

**DP Bottom-Up (O(n) time, O(n) space)**
```
dp[1] = 1 (only one way: 1 step)
dp[2] = 2 (two ways: 1+1 or 2)

For i from 3 to n:
  dp[i] = dp[i-1] + dp[i-2]
  (either came from (i-1) steps + 1 step, or (i-2) steps + 2 steps)
```

**Space Optimized (O(n) time, O(1) space)**
```
Instead of array, keep only prev two values
```

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| Top-Down (Memoization) | O(n) | O(n) |
| Bottom-Up | O(n) | O(n) |
| Optimized | O(n) | O(1) |

## Follow-up Questions
1. Can you climb 1, 2, or 3 steps? (Generalize)
2. Some stairs are forbidden?
