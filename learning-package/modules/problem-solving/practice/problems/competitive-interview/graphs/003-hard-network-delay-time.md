# Problem: Network Delay Time

**Category:** Graphs | **Difficulty:** Hard

## Problem Statement
Given directed weighted edges `times[i] = (u, v, w)` representing travel time from `u` to `v`, and starting node `k`, return time for all nodes to receive signal. If impossible, return -1.

## Constraints
- 1 <= n <= 100
- 1 <= times.length <= 6000
- 1 <= w <= 100

## Topics It Touches
- Shortest path
- Priority queue
- Weighted graphs

## Concepts & Algorithms
- Dijkstra's algorithm
- Min-heap for next closest node
- Relaxation step on edges

## Solution Approach
1. Build adjacency list
2. Initialize distances = INF, dist[k] = 0
3. Use min-heap of (distance, node)
4. Pop best node, relax neighbors
5. Answer is max(dist), if any INF return -1

## Complexity Analysis
- Time: O((V+E) log V)
- Space: O(V+E)

## Follow-up Questions
1. Why BFS fails for weighted edges?
2. Bellman-Ford when negative edges exist?
3. How to reconstruct shortest paths?
