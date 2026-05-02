# Problem: Linked List Cycle

**Category:** Linked Lists | **Difficulty:** Medium

## Problem Statement
Given `head` of a linked list, determine if the list has a cycle.

## Constraints
- Number of nodes in range [0, 10^4]

## Topics It Touches
- Pointer techniques
- Cycle detection
- Space optimization

## Concepts & Algorithms
- Floyd's Tortoise and Hare algorithm
- Fast pointer moves 2 steps, slow pointer 1 step
- If cycle exists, they meet

## Solution Approach
1. Initialize slow=head, fast=head
2. Move slow by 1, fast by 2 while possible
3. If they meet, cycle exists
4. If fast reaches null, no cycle

## Complexity Analysis
- Time: O(n)
- Space: O(1)

## Follow-up Questions
1. How to find cycle entry node?
2. HashSet-based approach comparison?
3. Can list be modified temporarily?
