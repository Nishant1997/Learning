# Problem: Validate Binary Search Tree

**Category:** Trees | **Difficulty:** Medium

## Problem Statement
Given root of binary tree, determine if it is a valid BST.

## Constraints
- Nodes: [1, 10^4]
- -2^31 <= Node.val <= 2^31-1

## Topics It Touches
- Tree invariants
- Range constraints
- Inorder traversal properties

## Concepts & Algorithms
- Every node must satisfy `(low < val < high)`
- Inorder traversal of BST is strictly increasing

## Solution Approach
1. Recursive bounds method:
   - validate(node, low, high)
   - fail if node.val not in open interval
2. Recurse left with high=node.val, right with low=node.val

## Complexity Analysis
- Time: O(n)
- Space: O(h)

## Follow-up Questions
1. Why local parent-child checks are insufficient?
2. Iterative inorder solution?
