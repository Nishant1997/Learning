# Problem: Binary Tree Maximum Path Sum

**Category:** Trees | **Difficulty:** Hard

## Problem Statement
Given root of binary tree, return maximum path sum. A path may start and end at any nodes, but must go down/up through parent-child edges without revisiting nodes.

## Constraints
- Nodes: [1, 3*10^4]
- -1000 <= Node.val <= 1000

## Topics It Touches
- Post-order DFS
- Tree DP
- Global state tracking

## Concepts & Algorithms
- Gain from child: `max(0, childGain)`
- Path through node: `node + leftGain + rightGain`
- Return to parent: `node + max(leftGain, rightGain)`

## Solution Approach
1. DFS each node
2. Compute left and right gains
3. Update global max using path through node
4. Return best downward gain

## Complexity Analysis
- Time: O(n)
- Space: O(h)

## Follow-up Questions
1. How to return actual path nodes?
2. Why clamp child gains at 0?
