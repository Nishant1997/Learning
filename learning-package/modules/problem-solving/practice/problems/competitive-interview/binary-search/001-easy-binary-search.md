# Problem: Binary Search

**Category:** Binary Search | **Difficulty:** Easy

## Problem Statement
Given a sorted array of integers `nums` and an integer `target`, return the index of `target` if found, otherwise return `-1`.

## Constraints
- 1 <= nums.length <= 10^4
- `nums` is sorted in ascending order
- All values are unique

## Topics It Touches
- Divide and conquer
- Loop invariants
- Boundary handling

## Concepts & Algorithms
- Mid computation: `mid = left + (right - left) / 2`
- Shrink search space by half each iteration

## Solution Approach
1. Initialize `left = 0`, `right = n-1`
2. While `left <= right`:
   - Compute `mid`
   - Compare `nums[mid]` with target
   - Move `left` or `right`
3. Return `-1` if not found

## Complexity Analysis
- Time: O(log n)
- Space: O(1)

## Follow-up Questions
1. Why avoid `(left + right) / 2` overflow risk?
2. How to return insertion position instead?
3. How to binary search descending arrays?
