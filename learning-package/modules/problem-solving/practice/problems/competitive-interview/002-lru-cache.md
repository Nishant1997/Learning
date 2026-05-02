# Problem: LRU Cache Design

**Platform:** LeetCode #146

## Problem Statement

Design a data structure that follows the constraints of a Least Recently Used (LRU) Cache.

Implement the `LRUCache` class:
- `LRUCache(int capacity)`: Initialize with positive size capacity
- `void put(int key, int value)`: Update or insert. Evict LRU item if capacity exceeded
- `int get(int key)`: Return value if exists, -1 otherwise

Both `get` and `put` must operate in **O(1) average time**.

```
LRUCache cache = new LRUCache(2);
cache.put(1, 1);      // cache: {1=1}
cache.put(2, 2);      // cache: {1=1, 2=2}
cache.get(1);         // returns 1, cache: {2=2, 1=1} (1 moved to end)
cache.put(3, 3);      // evicts key 2, cache: {1=1, 3=3}
cache.get(2);         // returns -1 (not found)
```

## Constraints

- 1 <= capacity <= 10^4
- 0 <= key <= 10^5
- 0 <= value <= 10^5
- At most 2 * 10^5 calls to get and put

## Topics It Touches

- Hash data structures
- Linked lists
- Design patterns
- Cache eviction policies

## Concepts & Algorithms

- **HashMap**: O(1) key lookup
- **Doubly Linked List**: O(1) insertion/deletion and LRU tracking
- **Sentinel Nodes**: Simplify edge case handling
- **Order preservation**: Track access order for eviction

## Solution Approach

**Only Viable Approach: HashMap + Doubly Linked List**

1. HashMap maps key → Node in linked list
2. Doubly linked list maintains LRU order:
   - Head: most recently used
   - Tail: least recently used
3. On `get(key)`:
   - Look up node in HashMap
   - Move node to head (mark as recently used)
4. On `put(key, value)`:
   - If key exists: update value, move to head
   - If new key: create node, add to head
   - If capacity exceeded: remove tail node

**Why this works:**
- HashMap gives O(1) access
- Doubly linked list gives O(1) reordering
- Combined: O(1) for both operations

## Complexity Analysis

| Operation | Time | Space |
|-----------|------|-------|
| get(key) | O(1) | - |
| put(key, value) | O(1) | O(capacity) |

## Key Insights

- Must maintain O(1) for BOTH get and put — single data structure insufficient
- Doubly linked list critical (singly linked can't remove predecessor)
- Sentinel nodes eliminate null checks at head/tail

## Common Mistakes

1. Using singly linked list: can't remove predecessor in O(1)
2. Not moving accessed item to head: eviction order wrong
3. Using TreeMap: operations become O(log n)

## Follow-up Questions

1. How to extend to LFU (Least Frequently Used) cache?
2. What if you need expiration times (TTL)?
3. How to make thread-safe for concurrent access?
