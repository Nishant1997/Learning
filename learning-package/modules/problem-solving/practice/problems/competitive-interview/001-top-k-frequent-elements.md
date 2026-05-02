# Problem: Top K Frequent Elements

**Platform:** LeetCode #347

## Problem Statement

Given an integer array `nums` and an integer `k`, return the `k` most frequent elements. You may return the answer in any order.

```
Input: nums = [1,1,1,2,2,3], k = 2
Output: [1,2]

Input: nums = [1], k = 1
Output: [1]
```

## Constraints

- 1 <= nums.length <= 10^5
- -10^4 <= nums[i] <= 10^4
- k is in the range [1, # of unique elements]
- Guaranteed answer is unique

## Topics It Touches

- Hash-based algorithms
- Heap data structures
- Sorting techniques
- Time complexity optimization

## Concepts & Algorithms

- **HashMap**: Frequency counting
- **Min-Heap/Priority Queue**: Track top K elements
- **Bucket Sort**: Alternative O(n) approach
- **Trade-offs**: HashMap + sort vs Heap

## Solution Approach

**Approach 1: HashMap + Heap (O(n log k))**
1. Count frequency of each number using HashMap
2. Use min-heap of size k to track top k elements
3. Return heap contents

**Approach 2: HashMap + Bucket Sort (O(n))**
1. Count frequencies
2. Create buckets by frequency (index = frequency)
3. Iterate buckets in reverse order, collect k elements

**Approach 3: HashMap + Sort (O(n log n))**
1. Count frequencies
2. Sort by frequency descending
3. Take first k

## Complexity Analysis

| Approach | Time | Space |
|----------|------|-------|
| Heap | O(n log k) | O(n) |
| Bucket | O(n) | O(n) |
| Sort | O(n log n) | O(n) |

## Key Insights

- Heap shines when k << n
- Bucket sort is theoretically optimal
- Choose based on constraints: time vs space

## Follow-up Questions

1. Can you solve in O(n) average time?
2. What if n is very large and doesn't fit in memory?
3. How to handle streaming input (online algorithm)?
