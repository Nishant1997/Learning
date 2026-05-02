# Problem: Two Sum

**Category:** Arrays & Strings | **Difficulty:** Medium

## Problem Statement

Given an array of integers `nums` and an integer `target`, return the **indices** of the two numbers that add up to `target`. You may assume each input has exactly one solution, and you cannot use the same element twice.

```
Input: nums = [2,7,11,15], target = 9
Output: [0,1]
Explanation: nums[0] + nums[1] == 9

Input: nums = [3,2,4], target = 6
Output: [1,2]
```

## Constraints
- 2 <= nums.length <= 10^4
- -10^9 <= nums[i] <= 10^9
- -10^9 <= target <= 10^9
- **Only one valid answer exists.**

## Topics It Touches
- Hash data structures
- Index tracking
- One-pass algorithms

## Concepts & Algorithms
- **HashMap**: Store value→index, lookup complement
- **Two Pointers**: Sorted array approach (lose original indices)
- **Complement insight**: If target=9 and num=2, need 7

## Solution Approach

**Optimal: HashMap One-Pass (O(n) time, O(n) space)**
```
Create HashMap: value → index

For each number:
  - complement = target - number
  - If complement in map: return [map[complement], current_index]
  - Else: map[number] = current_index
```

Why this works:
- Check for complement before adding current number (avoid using same element)
- First pass finds answer immediately upon encounter

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| HashMap | O(n) | O(n) |
| Sorting | O(n log n) | O(1) |
| Brute Force | O(n²) | O(1) |

## Common Mistakes
1. Returning -1 when not found (problem guarantees solution exists)
2. Checking complement AFTER adding current number (could use same element)
3. HashMap stores wrong mapping (value→index vs index→value)

## Example Trace
```
nums = [2,7,11,15], target = 9

i=0: num=2, complement=7
  7 not in map
  map: {2: 0}

i=1: num=7, complement=2
  2 in map!
  return [map[2], 1] = [0, 1] ✓
```

## Follow-up Questions
1. What if multiple solutions exist? (Return all pairs)
2. What if can reuse same element? (Need at least 2 of the value)
3. What if array is sorted? (Use two pointers)
