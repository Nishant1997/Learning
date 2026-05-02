# Problem: First Missing Positive

**Category:** Arrays | **Difficulty:** Hard

## Problem Statement
Given an unsorted integer array `nums`, return the smallest missing positive integer.

You must implement an algorithm that runs in O(n) time and uses O(1) extra space.

## Constraints
- 1 <= nums.length <= 10^5
- -2^31 <= nums[i] <= 2^31 - 1

## Topics It Touches
- In-place hashing
- Index mapping
- Array cyclic placement

## Concepts & Algorithms
- Place value `x` at index `x - 1` when `1 <= x <= n`
- Swap until each valid number is in correct position
- First index `i` where `nums[i] != i+1` is answer

## Solution Approach
1. Iterate array and cyclically swap valid values into their target indices
2. Scan array to find first mismatch `nums[i] != i+1`
3. If no mismatch, answer is `n+1`

## Complexity Analysis
- Time: O(n)
- Space: O(1)

## Follow-up Questions
1. Why is each element swapped at most once (amortized)?
2. How does this compare to HashSet-based O(n) space solution?
3. How would you explain correctness in interview terms?
