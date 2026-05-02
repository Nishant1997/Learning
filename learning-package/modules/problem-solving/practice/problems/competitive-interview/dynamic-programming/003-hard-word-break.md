# Problem: Word Break

**Category:** Dynamic Programming | **Difficulty:** Hard

## Problem Statement
Given string `s` and dictionary `wordDict`, return true if `s` can be segmented into space-separated sequence of dictionary words.

## Constraints
- 1 <= s.length <= 300
- 1 <= wordDict.length <= 1000

## Topics It Touches
- DP on strings
- Prefix matching
- State reachability

## Concepts & Algorithms
- DP boolean array: `dp[i]` means prefix `s[0..i)` is segmentable
- Transition using dictionary words or substring checks

## Solution Approach
1. Set `dp[0]=true`
2. For each i from 1..n:
   - For each j in [0, i):
     - if `dp[j]` and `s.substring(j, i)` in dict => `dp[i]=true`
3. Return `dp[n]`

## Complexity Analysis
- Time: O(n^2) substring checks (plus hashing)
- Space: O(n)

## Follow-up Questions
1. How to return all valid sentences (Word Break II)?
2. Trie optimization for large dictionary?
