# Problem: Min Stack

**Category:** Stacks & Queues | **Difficulty:** Medium

## Problem Statement
Design a stack that supports `push`, `pop`, `top`, and retrieving minimum element in constant time.

## Constraints
- Up to 3*10^4 operations

## Topics It Touches
- Stack design
- Auxiliary data structures

## Concepts & Algorithms
- Main stack for values
- Min stack for running minimums

## Solution Approach
1. On push(x): push x to value stack; if min stack empty or x <= min top, push x to min stack
2. On pop(): if popped value equals min top, pop min stack too
3. getMin(): return min stack top

## Complexity Analysis
- All operations: O(1)
- Space: O(n)

## Follow-up Questions
1. Can you do with one stack?
2. How to support getMax as well?
