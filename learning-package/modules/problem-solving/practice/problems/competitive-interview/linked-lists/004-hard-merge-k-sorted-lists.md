# Problem: Merge K Sorted Lists

**Category:** Linked Lists | **Difficulty:** Hard

## Problem Statement
Given an array of `k` sorted linked lists, merge them into one sorted linked list.

## Constraints
- k <= 10^4
- total nodes <= 10^4

## Topics It Touches
- Heap/PriorityQueue
- Divide and conquer
- Merge patterns

## Concepts & Algorithms
- Min-heap containing current head of each list
- Repeatedly extract min and push next node

## Solution Approach
1. Push non-null list heads into min-heap
2. Pop minimum node, append to output
3. If popped node has next, push next
4. Continue until heap empty

## Complexity Analysis
- Time: O(N log k)
- Space: O(k)

## Follow-up Questions
1. Compare with pairwise merge O(N log k)
2. Which is faster in practice and why?
