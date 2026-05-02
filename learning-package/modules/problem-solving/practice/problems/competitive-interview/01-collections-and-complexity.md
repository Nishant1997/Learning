# Competitive & Interview Problems: Collections and Complexity

## Problem 1 (Medium): Top K Frequent Elements

**LeetCode: #347**
**Pattern:** Hash Map + Heap / Bucket Sort

Given an integer array `nums` and an integer `k`, return the `k` most frequent elements. You may return the answer in any order.

```
Input: nums = [1,1,1,2,2,3], k = 2
Output: [1,2]

Input: nums = [1], k = 1
Output: [1]
```

**Constraints:**
- 1 <= nums.length <= 10^5
- k is in the range [1, # of unique elements]
- It is guaranteed that the answer is unique

**Follow-ups:**
1. Can you solve it in O(n log k) time complexity?
2. Can you solve it in O(n) average time?

---

## Problem 2 (Hard): LRU Cache

**LeetCode: #146**
**Pattern:** Hash Map + Doubly Linked List

Design a data structure that follows the constraints of an LRU (Least Recently Used) Cache.

Implement the `LRUCache` class:
- `LRUCache(int capacity)`: Initialize with positive size capacity
- `void put(int key, int value)`: Update or insert key-value. If capacity exceeded, evict LRU item
- `int get(int key)`: Return value if exists, else -1. Both get and put should be O(1)

```
LRUCache lru = new LRUCache(2);
lru.put(1, 1);       // cache: {1=1}
lru.put(2, 2);       // cache: {1=1, 2=2}
lru.get(1);          // returns 1, cache: {2=2, 1=1}
lru.put(3, 3);       // evicts key 2, cache: {1=1, 3=3}
lru.get(2);          // returns -1 (not found)
```

**Follow-ups:**
1. How would you handle concurrent access?
2. How to extend for LFU (Least Frequently Used)?

---

## Problem 3 (Medium): 3Sum

**LeetCode: #15**
**Pattern:** Sorting + Two Pointers

Given an integer array nums, return all the triplets [nums[i], nums[j], nums[k]] such that i != j != k != i and nums[i] + nums[j] + nums[k] == 0. The solution set must not contain duplicate triplets.

```
Input: nums = [-1,0,1,2,-1,-4]
Output: [[-1,-1,2],[-1,0,1]]

Input: nums = [0]
Output: []
```

**Constraints:**
- 3 <= nums.length <= 3000
- -10^5 <= nums[i] <= 10^5

**Follow-ups:**
1. Can you solve in O(n²) time?
2. How to handle when answer must be unique triplets?

---

## Problem 4 (Medium): Merge K Sorted Lists

**LeetCode: #23**
**Pattern:** Priority Queue / Divide & Conquer

You are given an array of k linked lists lists, each linked list is sorted in ascending order. Merge all the linked lists into one sorted linked list and return it.

```
Input: lists = [[1,4,5],[1,3,4],[2,6]]
Output: [1,1,2,1,3,4,4,5,6]
```

**Follow-ups:**
1. Compare Min-Heap approach vs Merge Sort approach
2. Time and space complexity tradeoffs

---

## Problem 5 (Hard): Sliding Window Maximum

**LeetCode: #239**
**Pattern:** Deque

You are given an array of integers nums, there is a sliding window of size k which is moving from the very left of the array to the very right. You can only see the k numbers in the window. Each time the sliding window moves right by one position.

Return the max value of each window.

```
Input: nums = [1,3,1,2,0,5], k = 3
Output: [3,3,2,5]
Explanation:
Window [1,3,1] max=3
Window [3,1,2] max=3
Window [1,2,0] max=2
Window [2,0,5] max=5
```

**Follow-ups:**
1. Can you solve in O(n) time?
2. What data structure helps?

---

## Problem 6 (Hard): Design HashMap

**LeetCode: #706**
**Pattern:** Hash Function + Collision Handling

Design a HashMap without using any built-in hash table libraries.

Implement:
- `void put(int key, int value)`
- `int get(int key)`
- `void remove(int key)`

Handle collisions using chaining or open addressing.

**Constraints:**
- 0 <= key, value <= 10^6
- At most 10^4 calls to put, get, remove

---

## Problem 7 (Medium): Majority Element

**LeetCode: #169**
**Pattern:** Sorting / Moore's Voting Algorithm

Given an array nums of size n, return the majority element. The majority element is the element that appears more than ⌊n / 2⌋ times.

```
Input: nums = [3,2,3]
Output: 3

Input: nums = [2,2,1,1,1,2,2]
Output: 2
```

**Follow-up:** Can you solve it in O(n) time and O(1) space?

---

## Solutions Checklist

- [ ] Time complexity analyzed
- [ ] Space complexity justified
- [ ] Edge cases handled (empty, duplicates, single element)
- [ ] Alternative approaches compared
- [ ] Code is concise and readable
