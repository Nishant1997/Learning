# Problem: Sliding Window Maximum

**Platform:** LeetCode #239

## Problem Statement

You are given an array of integers `nums` and an integer `k`. There is a sliding window of size `k` moving from the very left to the very right of the array. Return the maximum value in each window.

```
Input: nums = [1,3,1,2,0,5], k = 3
Output: [3,3,2,5]

Explanation:
Window [1,3,1]   → max = 3
Window [3,1,2]   → max = 3
Window [1,2,0]   → max = 2
Window [2,0,5]   → max = 5
```

## Constraints

- 1 <= nums.length <= 10^5
- -10^4 <= nums[i] <= 10^4
- 1 <= k <= nums.length

## Topics It Touches

- Sliding window technique
- Queue data structures
- Optimization from brute force
- Monotonic structures

## Concepts & Algorithms

- **Deque (Double-ended queue)**: Store indices in decreasing order
- **Sliding window**: Maintain fixed-size window
- **Monotonic deque**: Key element indices in decreasing order of values
- **Time complexity optimization**: From O(n*k) → O(n)

## Solution Approach

**Naive: Brute Force (O(n*k))**
- For each window of size k, find max
- Too slow for large arrays

**Optimal: Monotonic Deque (O(n))**

1. Maintain deque of indices in decreasing order of their values
2. Front of deque: index of max in current window
3. Slide window:
   - Remove indices outside current window from front
   - Remove indices ≤ current value from back (they're not max anymore)
   - Add current index to back
   - Add front value to result

**Why monotonic deque works:**
- We only care about potential maximums
- If current element > previous, previous can never be max in any future window
- So we discard it (remove from back)
- Elements in deque are ordered by value: largest at front

## Complexity Analysis

| Approach | Time | Space |
|----------|------|-------|
| Brute Force | O(n*k) | O(1) |
| Deque | O(n) | O(k) |
| Heap (PriorityQueue) | O(n log k) | O(k) |

## Key Insights

- **Deque choice critical**: Must support efficient removal from both ends
- **Index storage, not values**: Simplifies window boundary detection
- **Monotonic discipline**: Maintain decreasing order throughout

## Common Mistakes

1. Using PriorityQueue: no O(1) removal of arbitrary elements (is O(n))
2. Storing values instead of indices: can't track invalid elements
3. Not removing out-of-bounds elements: wrong answer

## Example Trace (nums = [1,3,1,2,0,5], k = 3)

```
Window 0: nums[0..2] = [1,3,1]
  Deque: [1(idx 1)]  → max = 3
  
Window 1: nums[1..3] = [3,1,2]
  Remove idx 0, add idx 3
  Deque: [1(idx 1)]  → max = 3
  
Window 2: nums[2..4] = [1,2,0]
  Remove idx 1, add idx 4
  Deque: [3(idx 3)]  → max = 2
  
Window 3: nums[3..5] = [2,0,5]
  Remove idx 3, add idx 5 (removes idx 4 from back)
  Deque: [5(idx 5)]  → max = 5
```

## Follow-up Questions

1. What if you need minimum in each window? (Same approach)
2. What if k is very large (close to n)? (Deque still optimal)
3. How to handle streaming input (max arrives incrementally)?
