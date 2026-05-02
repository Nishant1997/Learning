# Problem: Valid Parentheses

**Category:** Stacks & Queues | **Difficulty:** Easy

## Problem Statement

Given a string `s` containing just `(`, `)`, `{`, `}`, `[`, `]`, determine if input is valid.

Valid requirements:
- Each opening bracket has corresponding closing bracket
- Brackets close in correct order
- Every closing bracket has corresponding opening

```
Input: s = "()"
Output: true

Input: s = "()[]{}"
Output: true

Input: s = "([)]"
Output: false (wrong order)

Input: s = "([])"
Output: true
```

## Constraints
- 1 <= s.length <= 10^4
- s contains only `()[]{}`

## Topics It Touches
- Stack data structure
- Matching/pairing problems
- LIFO principle

## Concepts & Algorithms
- **Stack**: Perfect for matching nested structures
- **Character mapping**: Map closing → opening
- **Push-pop pattern**: LIFO ensures order

## Solution Approach

**Mandatory Stack Approach (O(n) time, O(n) space)**
```
1. Push opening brackets onto stack
2. For closing bracket:
   - Stack empty? Invalid
   - Top of stack matches? Pop and continue
   - Else: Invalid
3. End: stack must be empty
```

Why stack required:
- Need to match most recent opening (LIFO)
- Can't match with simple counter (order matters)

## Complexity Analysis
| Approach | Time | Space |
|----------|------|-------|
| Stack | O(n) | O(n) |

## Common Mistakes
1. Using counter instead of stack (fails: `([)]`)
2. Not checking if stack empty before pop
3. Checking if stack empty at end (closing bracket extra)

## Example Trace
```
s = "([)]"

i=0: '(' → push, stack = ['(']
i=1: '[' → push, stack = ['(', '[']
i=2: ')' → closing
     top='[', mapping[')']='('
     '[' != '(' → return false ✓
```

## Follow-up Questions
1. What if string can have other characters (ignore them)?
2. How to return index of first invalid bracket?
3. How to suggest fix (minimum adds)?
