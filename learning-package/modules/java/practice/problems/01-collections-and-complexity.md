# Problems: Collections and Complexity Analysis

## Problem 1 (Medium): Top K Frequent Words

**Type:** Algorithm + Production (real use case: trending topics)

**Problem Statement:**
Given a list of words and an integer K, find the K most frequent words sorted by frequency (descending), then alphabetically for ties.

```java
// Input: words = ["apple", "banana", "apple", "cherry", "banana", "apple"], k = 2
// Output: ["apple", "banana"]
```

**Constraints:**
- 1 ≤ words.length ≤ 1M
- 1 ≤ k ≤ unique words
- Word length ≤ 100

**Follow-up Questions:**
1. What's the time complexity and space tradeoff?
2. How would you handle this if the words stream came in real-time (unbounded)?
3. In production, what if K changed after we computed? How would you store the result efficiently?

**Hints:**
- Use HashMap to count frequencies
- Consider PriorityQueue for top-K in O(n log k)
- Think about min-heap vs max-heap

---

## Problem 2 (Hard): LRU Cache Design

**Type:** System Design + Interview

**Problem Statement:**
Design an LRU (Least Recently Used) Cache that supports:
- `get(key)`: return value if exists, -1 otherwise (and mark as recently used)
- `put(key, value)`: add or update key-value (mark as recently used). If cache size exceeds capacity, evict least recently used.

**Constraints:**
- get/put operations must be O(1)
- Capacity is fixed at construction time
- Thread-safe implementation preferred

```java
LRUCache cache = new LRUCache(2);
cache.put(1, 1);
cache.put(2, 2);
cache.get(1);      // return 1
cache.put(3, 3);   // evict 2 (least recently used)
cache.get(2);      // return -1 (not found)
```

**Production Context:**
This is used in real systems: CPU caches, database buffer pools, CDN caches, HTTP response caches.

**Hints:**
- Combine HashMap + DoublyLinkedList
- Move accessed node to tail (most recently used)
- Remove from head (least recently used) on capacity overflow

**Follow-up:**
1. Make it thread-safe. Can you avoid a coarse lock?
2. How would you extend it to support TTL (time-to-live) per entry?
3. What if you had multiple threads contending on the same key?

---

## Problem 3 (Medium): Implement a Thread-Safe Bounded Queue

**Type:** Production (real use case: task queues in background services)

**Problem Statement:**
Implement a bounded queue that:
- Blocks on `put()` if full
- Blocks on `get()` if empty
- Is thread-safe for concurrent producers/consumers
- Supports timeout on blocking operations

```java
BoundedQueue<Task> q = new BoundedQueue<>(100);
q.put(task1);                    // blocks if full
Task t = q.get(1, TimeUnit.SECONDS); // blocks if empty, times out after 1s
```

**Constraints:**
- Fixed capacity
- Multiple threads reading/writing concurrently
- No busy-waiting

**Real Scenario:**
Your service processes incoming from an API. You need a bounded queue to prevent memory explosion if the processor falls behind. At capacity, reject new requests or block.

**Hints:**
- Use `ReentrantLock` + `Condition` for signaling
- Maintain two conditions: `notFull`, `notEmpty`
- Wake up waiting threads when state changes

---

## Problem 4 (Hard): Detect Slow Query Pattern in Stream

**Type:** Production Debugging

**Problem Statement:**
You have a stream of SQL query execution events:
```java
record QueryEvent(String sql, long durationMs, long timestamp) {}
```

Detect if queries matching a specific pattern are experiencing excessive latency (e.g., >1000ms more than baseline).

**Requirements:**
- Track baseline latency per query pattern (first 100 occurrences average)
- Flag if latest 10 queries exceed baseline + 1000ms threshold
- Output which queries are anomalies and by how much

**Real Production Scenario:**
In a payment service, a specific user lookup query suddenly goes from 5ms to 800ms. Your monitoring system should auto-detect and alert.

```java
// Input stream:
QueryEvent { "SELECT * FROM users WHERE id=?", 5, 1000000 }
QueryEvent { "SELECT * FROM users WHERE id=?", 7, 1000050 }
... (98 more, all ~5ms)
QueryEvent { "SELECT * FROM users WHERE id=?", 850, 1000500 } // ANOMALY
```

**Hints:**
- Normalize SQL queries (ignore literals) to detect patterns
- Keep sliding window of recent queries
- Compare tail latencies to baseline percentiles (p50, p99)

---

## Problem 5 (Medium): Find Duplicate Elements in Limited Memory

**Type:** Algorithm (classic interview problem with production twist)

**Problem Statement:**
Given an array of n+1 integers where each integer is between 1 and n (inclusive), find one duplicate. You must not modify the array and use O(1) extra space.

```java
// Input:  [1, 3, 4, 2, 2]
// Output: 2  (duplicate exists)

// Input:  [3, 1, 3, 4, 2]
// Output: 3  (duplicate exists)
```

**Follow-up (Production):**
In a distributed system with billions of user IDs, you suspect there's duplicate user registrations. You stream the IDs but have only 256MB available. How would you detect duplicates?

**Hints (Algorithm):**
- Floyd's cycle detection (tortoise & hare)
- Think of array as a linked list where arr[i] is a pointer to index arr[i]
- Find cycle, then find cycle start

**Hints (Production):**
- Bloom filters for probabilistic duplicate detection
- HyperLogLog for counting unique elements
- MinHash techniques

---

## Problem 6 (Hard): Implement HashMap from Scratch

**Type:** Interview + System Design

**Problem Statement:**
Implement a HashMap that:
- Supports `put(key, value)` and `get(key)`
- Handles hash collisions via chaining or open addressing
- Auto-expands capacity when load factor exceeds 0.75
- Maintains reasonable amortized O(1) performance

```java
HashMap<String, Integer> map = new HashMap<>();
map.put("alice", 25);
map.put("bob", 30);
System.out.println(map.get("alice")); // 25
System.out.println(map.get("charlie")); // null (not found)
```

**Real Context:**
Understanding HashMap internals helps with:
- Debugging hash collisions
- Choosing appropriate initial capacity
- Understanding rehashing cost
- Knowing when to use TreeMap instead

**Hints:**
- Use array of buckets
- Each bucket is a linked list (for chaining) or probe sequence (for open addressing)
- Implement `hashCode()` and `equals()` correctly
- Detect load factor and trigger resize

**Follow-up:**
1. How would you make it thread-safe? (introduces segment locking concept)
2. What's the cost of rehashing all entries on resize?
3. How does Java 8+ optimize collision chains with red-black trees?

---

## Solutions Checklist

After solving each problem, verify:

- [ ] Time complexity clearly stated and optimal
- [ ] Space complexity optimal
- [ ] Edge cases handled (empty, null, single element, duplicates)
- [ ] Code is idiomatic Java (not C++ translated)
- [ ] If concurrent: thread-safety justified
- [ ] If DSA: proof of correctness sketched
- [ ] Production version: observability/logging included

---

## Interview Preparation

**For Medium Problems:**
- Solve in <25 minutes
- Explain approach before coding
- State complexity

**For Hard Problems:**
- Solve in <45 minutes
- Walk through example before coding
- Discuss tradeoffs (time vs space, simplicity vs performance)
- Mention production gotchas

**Study Cycle:**
1. Read problem without solution
2. Brainstorm approach (5 min)
3. Code solution (20-40 min depending on difficulty)
4. Review solution checklist
5. One week later: re-solve from memory with same time limit
