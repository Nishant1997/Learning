# Problem: Coin Change

**Category:** Dynamic Programming | **Difficulty:** Medium

## Problem Statement
Given `coins` and `amount`, return minimum number of coins needed to make up amount, or -1 if impossible.

## Constraints
- 1 <= coins.length <= 12
- 1 <= coins[i] <= 2^31-1
- 0 <= amount <= 10^4

## Topics It Touches
- Unbounded knapsack
- Bottom-up DP
- State transitions

## Concepts & Algorithms
- DP state: `dp[x] = min coins to form amount x`
- Transition: `dp[x] = min(dp[x], dp[x-coin] + 1)`

## Solution Approach
1. Initialize dp with INF, dp[0]=0
2. For x from 1..amount:
   - Try each coin if `x-coin >= 0`
3. If dp[amount] remains INF return -1 else dp[amount]

## Complexity Analysis
- Time: O(amount * coins.length)
- Space: O(amount)

## Follow-up Questions
1. How to return actual coin combination?
2. How does greedy fail for `[1,3,4], amount=6`?
