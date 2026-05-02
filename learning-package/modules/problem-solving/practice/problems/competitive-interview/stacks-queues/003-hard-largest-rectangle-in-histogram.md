# Problem: Largest Rectangle in Histogram

**Category:** Stacks & Queues | **Difficulty:** Hard

## Problem Statement
Given array `heights` representing histogram bar heights, return area of largest rectangle.

## Constraints
- 1 <= heights.length <= 10^5
- 0 <= heights[i] <= 10^4

## Topics It Touches
- Monotonic stack
- Range expansion
- Amortized analysis

## Concepts & Algorithms
- Maintain increasing stack of indices
- When current height smaller, pop and compute rectangle where popped is min height

## Solution Approach
1. Iterate bars plus sentinel 0 at end
2. While stack top height > current height:
   - pop index `h`
   - width = currentIndex - newStackTop - 1
   - area = heights[h] * width
3. Push current index

## Complexity Analysis
- Time: O(n)
- Space: O(n)

## Follow-up Questions
1. How to derive nearest smaller to left/right approach?
2. Extend to maximal rectangle in binary matrix?
