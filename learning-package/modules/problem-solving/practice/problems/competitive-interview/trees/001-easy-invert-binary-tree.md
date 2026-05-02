# Problem: Invert Binary Tree

**Category:** Trees | **Difficulty:** Easy

## Problem Statement

Given the `root` of a binary tree, invert the tree (mirror image) and return its root.

```
    1                 1
   / \               / \
  2   3      →      3   2
 / \                     / \
4   5                   5   4

Output: [1,3,2,null,null,5,4]
```

## Constraints
- Number of nodes: 0 to 100
- -100 <= Node.val <= 100

## Topics It Touches
- Tree traversal
- Recursive problem solving
- DFS approach

## Concepts & Algorithms
- **Recursion**: Invert left subtree and right subtree
- **Swap operation**: Exchange left and right children
- **Base case**: null node

## Solution Approach

**Recursive DFS (O(n) time, O(h) space)**
```
If root is null: return null

Swap root.left and root.right
Recursively invert root.left
Recursively invert root.right
Return root
```

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| Recursive | O(n) | O(h) |
| Iterative (Queue) | O(n) | O(w) |

## Follow-up Questions
1. Can you do iterative with BFS/queue?
2. Can you do in-place without extra space?
