# Problem: House Robber

**Category:** Dynamic Programming | **Difficulty:** Medium

## Problem Statement
Given array `nums` where each element is money in a house, you cannot rob adjacent houses. Return maximum amount that can be robbed.

## Constraints
- 1 <= nums.length <= 100
- 0 <= nums[i] <= 400

## Topics It Touches
- 1D DP
- Include/exclude transitions

## Concepts & Algorithms
- `dp[i] = max(dp[i-1], dp[i-2] + nums[i])`
- Space-optimized with two variables

## Solution Approach
1. Handle small n
2. Iterate houses, track prev2 and prev1
3. current = max(prev1, prev2 + nums[i])

## Complexity Analysis
- Time: O(n)
- Space: O(1)

## Follow-up Questions
1. Circular houses variant (House Robber II)?
2. Tree-structured houses (House Robber III)?
