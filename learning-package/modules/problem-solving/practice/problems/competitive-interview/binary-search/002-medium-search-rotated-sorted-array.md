# Problem: Search in Rotated Sorted Array

**Category:** Binary Search | **Difficulty:** Medium

## Problem Statement
There is an integer array `nums` sorted in ascending order (with unique values), then rotated at an unknown pivot. Given `nums` and `target`, return its index or `-1`.

## Constraints
- 1 <= nums.length <= 5000
- All values are unique

## Topics It Touches
- Modified binary search
- Pivot reasoning
- Sorted-half detection

## Concepts & Algorithms
- At least one half `[left..mid]` or `[mid..right]` is sorted
- Decide if target is in sorted half, then eliminate the other half

## Solution Approach
1. Binary search loop
2. At each mid:
   - If left half sorted:
     - If target in that range, move right
     - else move left
   - Else right half sorted:
     - If target in range, move left
     - else move right

## Complexity Analysis
- Time: O(log n)
- Space: O(1)

## Follow-up Questions
1. What changes when duplicates are allowed?
2. How to find pivot index first and then search?
3. Which approach is easier to prove correct?
