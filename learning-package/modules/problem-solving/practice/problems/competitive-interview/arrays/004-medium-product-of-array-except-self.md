# Problem: Product of Array Except Self

**Category:** Arrays | **Difficulty:** Medium

## Problem Statement
Given an integer array `nums`, return an array `answer` such that `answer[i]` is equal to the product of all elements of `nums` except `nums[i]`.

You must solve it **without division** and in O(n) time.

## Constraints
- 2 <= nums.length <= 10^5
- -30 <= nums[i] <= 30
- Product fits in 32-bit integer

## Topics It Touches
- Prefix/suffix products
- In-place optimization
- Space optimization

## Concepts & Algorithms
- Prefix product array
- Suffix product running variable
- Two-pass linear scan

## Solution Approach
1. Build prefix products: `ans[i] = nums[0..i-1]`
2. Traverse from right with `suffix` product
3. Multiply `ans[i] *= suffix`, update `suffix *= nums[i]`

## Complexity Analysis
- Time: O(n)
- Space: O(1) extra (excluding output)

## Follow-up Questions
1. What if division is allowed?
2. What if there are zeros in the array?
3. How would you adapt for big integer overflow?
