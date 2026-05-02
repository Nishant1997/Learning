# Problem: Median of Two Sorted Arrays

**Category:** Binary Search | **Difficulty:** Hard

## Problem Statement
Given two sorted arrays `nums1` and `nums2` of sizes m and n, return median of two arrays in O(log(m+n)).

## Constraints
- 0 <= m,n <= 1000
- 1 <= m+n <= 2000

## Topics It Touches
- Binary search on partition
- Order statistics
- Edge condition handling

## Concepts & Algorithms
- Partition arrays such that left half size == right half size
- `maxLeft <= minRight` across partition boundary

## Solution Approach
1. Binary search on smaller array partition `i`
2. Compute partition `j` in other array
3. Check partition validity with boundary values
4. If valid, compute median from border elements

## Complexity Analysis
- Time: O(log(min(m,n)))
- Space: O(1)

## Follow-up Questions
1. Why binary search only on smaller array?
2. How to adapt for kth smallest?
