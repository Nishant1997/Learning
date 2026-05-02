# Problem: Course Schedule

**Category:** Graphs | **Difficulty:** Medium

## Problem Statement
There are `numCourses` courses and prerequisites pairs `[a, b]` meaning you must take `b` before `a`. Return `true` if you can finish all courses.

## Constraints
- 1 <= numCourses <= 2000
- 0 <= prerequisites.length <= 5000

## Topics It Touches
- Directed graphs
- Cycle detection
- Topological sorting

## Concepts & Algorithms
- Kahn's algorithm (BFS indegree)
- DFS cycle detection (3-state coloring)

## Solution Approach
1. Build adjacency list and indegree array
2. Push indegree-0 nodes into queue
3. Process queue and reduce indegrees
4. If processed count == numCourses, no cycle

## Complexity Analysis
- Time: O(V + E)
- Space: O(V + E)

## Follow-up Questions
1. How to return valid course order?
2. DFS vs BFS topological sort pros/cons?
3. What if prerequisites stream in online?
