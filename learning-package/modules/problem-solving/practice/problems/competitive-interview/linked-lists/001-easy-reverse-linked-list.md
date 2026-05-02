# Problem: Reverse Linked List

**Category:** Linked Lists | **Difficulty:** Easy

## Problem Statement

Given the `head` of a singly linked list, reverse the list and return the reversed list.

```
Input: head = [1,2,3,4,5]
Output: [5,4,3,2,1]

Input: head = [1,2]
Output: [2,1]

Input: head = []
Output: []
```

## Constraints
- Number of nodes: 0 to 5000
- -5000 <= Node.val <= 5000

## Topics It Touches
- Linked list manipulation
- Pointer management
- Iterative vs recursive approaches

## Concepts & Algorithms
- **Three-pointer technique**: prev, curr, next
- **Recursive reversal**: Call stack for reversal
- **In-place reversal**: No extra space needed

## Solution Approach

**Iterative (O(n) time, O(1) space)**
```
Initialize: prev = null, curr = head

While curr != null:
  next = curr.next          (save next before overwrite)
  curr.next = prev          (reverse pointer)
  prev = curr               (move prev forward)
  curr = next               (move curr forward)

Return prev (new head)
```

**Recursive (O(n) time, O(n) space for call stack)**
```
Base case: if head or head.next is null: return head
Recursive: reverse(head.next) sets rest's next to current, return rest
Set head.next.next = head to reverse edge
Set head.next = null to break forward link
```

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| Iterative | O(n) | O(1) |
| Recursive | O(n) | O(n) |

## Common Mistakes
1. Losing reference to next node before reversing
2. Creating infinite loop (not updating pointers correctly)
3. Not setting head.next = null at end

## Example Trace (Iterative)
```
head = [1,2,3]

Initially: prev=null, curr=1, next=null

Step 1: next=2, 1.next=null, prev=1, curr=2
  List: 1 ← null, curr→2

Step 2: next=3, 2.next=1, prev=2, curr=3
  List: 2 ← 1 ← null, curr→3

Step 3: next=null, 3.next=2, prev=3, curr=null
  List: 3 ← 2 ← 1 ← null

Return prev=3 ✓
```

## Follow-up Questions
1. Can you reverse in-place recursively?
2. Reverse every k nodes?
3. Reverse in pairs (1→2, 3→4)?
