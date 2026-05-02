# Problem: Trapping Rain Water

**Category:** Arrays & Strings | **Difficulty:** Hard

## Problem Statement

Given `n` non-negative integers representing an elevation map where width of each bar is 1, compute how much water it can trap after raining.

```
Input: height = [0,1,0,2,1,0,1,3,2,1,2,1]
Output: 6
Explanation:
  |
  #     #
# # # # # # # #
0 1 0 2 1 0 1 3 2 1 2 1
Water trapped between bars = 6 units
```

## Constraints
- n == height.length
- 1 <= n <= 2*10^4
- 0 <= height[i] <= 10^5

## Topics It Touches
- Array preprocessing
- Two pointers
- Dynamic programming
- Optimization techniques

## Concepts & Algorithms
- **Precomputation**: Left max, right max arrays
- **Two Pointers**: Water trapped = min(left_max, right_max) - height[i]
- **DP approach**: Build prefix/suffix maximums

## Solution Approach

**Optimal: Two Pointers with Precomputation (O(n) time, O(n) space)**

Water trapped at position i:
```
trapped[i] = min(max_left[i], max_right[i]) - height[i]
```

Algorithm:
```
1. Build left_max: max height from left up to i
2. Build right_max: max height from right down to i
3. For each position: trapped = min(left_max[i], right_max[i]) - height[i]
4. Sum all trapped water
```

**Better Two Pointers (O(n) time, O(1) space)**
```
left_ptr = 0, right_ptr = n-1
left_max = 0, right_max = 0

While left_ptr < right_ptr:
  If height[left_ptr] < height[right_ptr]:
    If height[left_ptr] >= left_max: left_max = height[left_ptr]
    Else: trapped += left_max - height[left_ptr]
    left_ptr++
  Else:
    Similar logic for right side
```

Why right pointer version works:
- As left_ptr moves right, left_max increases monotonically
- Water trapped depends on min(left_max, right_max)
- If height[left] < height[right], we know right_max >= height[right] >= height[left]
- So water at left = left_max - height[left] (right_max doesn't matter)

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| Left+Right max arrays | O(n) | O(n) |
| Two Pointers | O(n) | O(1) |
| Brute Force | O(n²) | O(1) |

## Common Mistakes
1. Not recognizing need for preprocessing
2. Two pointers without understanding why right_max doesn't need explicit tracking
3. Off-by-one errors in boundary conditions

## Example Trace
```
height = [0,1,0,2,1,0,1,3,2,1,2,1]

left_max:  [0,1,1,2,2,2,2,3,3,3,3,3]
right_max: [3,3,3,3,3,3,3,3,2,2,2,1]

i=0: min(0,3) - 0 = 0
i=1: min(1,3) - 1 = 0
i=2: min(1,3) - 0 = 1
i=3: min(2,3) - 2 = 0
i=4: min(2,3) - 1 = 1
i=5: min(2,3) - 0 = 2
i=6: min(2,3) - 1 = 1
i=7: min(3,3) - 3 = 0
i=8: min(3,2) - 2 = 0
i=9: min(3,2) - 1 = 1
i=10: min(3,2) - 2 = 0
i=11: min(3,1) - 1 = 0

Total: 0+0+1+0+1+2+1+0+0+1+0+0 = 6 ✓
```

## Follow-up Questions
1. What if you need to return indices, not amount, of trapped water?
2. What if heights can be negative?
3. 2D version: rain water trapped in 2D grid?
