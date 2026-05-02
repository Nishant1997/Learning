# Problem: Design Rate Limiter

**Category:** Generic Interview | **Difficulty:** Medium

## Problem Statement
Design per-user API rate limiter: allow max 100 requests per minute per user.

## Constraints
- 1M active users
- Decision latency < 5ms
- Horizontal scaling required

## Topics It Touches
- System design fundamentals
- Hashing and counters
- Time-window algorithms

## Concepts & Algorithms
- Fixed window
- Sliding log
- Token bucket / leaky bucket
- Redis atomic increments with expiry

## Solution Approach
1. Key = `userId:minuteBucket`
2. Increment counter atomically in Redis
3. If counter > limit, reject request
4. Add observability metrics for rejected traffic

## Complexity Analysis
- Time: O(1) per request
- Space: O(active users per window)

## Follow-up Questions
1. How to avoid burst at window boundary?
2. Multi-region consistency strategy?
