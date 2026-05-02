# Problem: Merge Two Sorted Lists

**Category:** Linked Lists | **Difficulty:** Medium

## Problem Statement
Merge two sorted linked lists and return it as a sorted list.

## Constraints
- Nodes in each list: [0, 50]
- -100 <= Node.val <= 100

## Topics It Touches
- Pointer merge pattern
- Dummy head technique

## Concepts & Algorithms
- Two-pointer traversal
- Stable merge

## Solution Approach
1. Use dummy node and tail pointer
2. Compare current nodes of both lists
3. Append smaller node to tail and advance
4. Append remainder of non-empty list

## Complexity Analysis
- Time: O(m+n)
- Space: O(1)

## Follow-up Questions
1. Recursive implementation?
2. Merge k sorted lists extension?
