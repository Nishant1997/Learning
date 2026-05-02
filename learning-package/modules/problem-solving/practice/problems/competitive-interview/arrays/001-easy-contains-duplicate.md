# Problem: Contains Duplicate

**Category:** Arrays & Strings | **Difficulty:** Easy

## Problem Statement

Given an integer array `nums`, return `true` if any value appears at least twice in the array, and return `false` if every element is distinct.

```
Input: nums = [1,2,3,1]
Output: true

Input: nums = [1,2,3,4]
Output: false

Input: nums = [99,99]
Output: true
```

## Constraints
- 1 <= nums.length <= 10^5
- -10^9 <= nums[i] <= 10^9

## Topics It Touches
- Hash Sets
- Array traversal
- Time-space tradeoffs

## Concepts & Algorithms
- **HashSet**: O(1) lookup, O(n) space
- **Sorting**: O(n log n) time, O(1) space alternative

## Solution Approach

**Approach 1: HashSet (O(n) time, O(n) space)**
```
For each number:
  - If in set: return true (duplicate found)
  - Else: add to set
Return false
```

**Approach 2: Sorting (O(n log n) time, O(1) space)**
```
Sort array
For each adjacent pair:
  - If equal: duplicate found
```

**Why approach 1 is preferred:** O(n) is better than O(n log n), HashSet is standard.

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| HashSet | O(n) | O(n) |
| Sorting | O(n log n) | O(1) |

## Common Mistakes
1. Using HashSet but not checking before insert
2. Not returning true immediately on first duplicate

## Follow-up Questions
1. Can you do it in O(1) space without modifying array?
2. What if you can modify the array? (Mark visited with negative index)
