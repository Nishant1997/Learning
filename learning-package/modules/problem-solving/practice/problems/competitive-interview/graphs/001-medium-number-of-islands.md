# Problem: Number of Islands

**Category:** Graphs | **Difficulty:** Medium

## Problem Statement
Given a 2D grid of `'1'`s (land) and `'0'`s (water), return the number of islands.

## Constraints
- 1 <= m, n <= 300
- Grid contains only `'0'` and `'1'`

## Topics It Touches
- Graph traversal
- Grid DFS/BFS
- Connected components

## Concepts & Algorithms
- Treat each land cell as graph node
- Explore connected neighbors (up/down/left/right)
- Mark visited cells

## Solution Approach
1. Iterate each cell
2. If unvisited land found, increment count and run DFS/BFS flood fill
3. Mark all reachable land as visited

## Complexity Analysis
- Time: O(m*n)
- Space: O(m*n) worst-case recursion/queue

## Follow-up Questions
1. How to avoid recursion stack overflow?
2. How to count island sizes too?
3. How would this change for 8-direction adjacency?
