# Problem: Binary Tree Level Order Traversal

**Category:** Trees | **Difficulty:** Medium

## Problem Statement
Return the level-order traversal of a binary tree's nodes (left to right, level by level).

## Constraints
- Number of nodes: [0, 2000]

## Topics It Touches
- BFS traversal
- Queue usage
- Layered processing

## Concepts & Algorithms
- Queue stores nodes of current frontier
- Process queue size each round to isolate one level

## Solution Approach
1. If root null return empty
2. Push root to queue
3. While queue not empty:
   - Read current level size
   - Pop `size` nodes and add values to level list
   - Push children
4. Add each level list to result

## Complexity Analysis
- Time: O(n)
- Space: O(w) where w is max width

## Follow-up Questions
1. Zigzag level-order variant?
2. DFS version with depth parameter?
