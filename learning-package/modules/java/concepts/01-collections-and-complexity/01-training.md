# Collections and Complexity — Training

## Why This Matters

Choosing the wrong collection is one of the most common sources of hidden performance bugs. A list scan that "worked fine in testing" becomes a 10-second response time in production once the dataset grows. Collection choice is also a primary signal interviewers use to gauge your data-structure intuition.

---

## The Mental Model: What Question Is the Collection Answering?

Every collection answers one of five fundamental questions:

| Question | Best Structure | Why |
|---|---|---|
| Is this item present? | `HashSet` | O(1) average lookup |
| What's the value for this key? | `HashMap` | O(1) average lookup |
| What items are in sorted order? | `TreeSet` / `TreeMap` | O(log n), maintains order |
| What item has highest priority? | `PriorityQueue` | O(log n) insert/remove-min |
| What was inserted first? | `LinkedHashMap` / `ArrayDeque` | Preserves insertion order |

Before writing code, ask: **Which question am I actually answering?**

---

## Core Data Structures — Deep Understanding

### ArrayList
- Backed by a resizable array
- O(1) amortized append (occasionally O(n) when resizing — but amortized over n appends = O(1) per append)
- O(1) random read by index — directly offset into memory
- O(n) insert or delete at middle — everything after must shift
- **Cache-friendly**: elements are contiguous in memory → CPU prefetcher loads adjacent elements automatically

```java
List<String> items = new ArrayList<>();
items.add("a");          // O(1) amortized
items.get(0);            // O(1) - direct array index
items.add(0, "first");   // O(n) - shifts all elements right
items.remove(0);         // O(n) - shifts all elements left
```

**When to choose:** You mostly append and random-read. Your iteration is sequential.

---

### LinkedList
- Doubly-linked nodes scattered in heap memory
- O(1) insert/delete at **known** position (head, tail, or cursor you hold)
- O(n) to reach index i — must traverse from head
- **Cache-unfriendly**: each node is a separate object allocation; traversal follows pointer chains

```java
LinkedList<String> items = new LinkedList<>();
items.addFirst("first");    // O(1) - head insert
items.addLast("last");      // O(1) - tail insert
items.get(5);               // O(n) - must traverse!
```

**When to choose:** Rarely. Only when you have a cursor and are doing intensive middle insertions at that cursor. In practice, `ArrayDeque` beats `LinkedList` as a queue/stack.

> **Common mistake:** "LinkedList is O(1) insert, so it's fast." That's only true if you already have the node reference. Getting to that node is O(n).

---

### HashMap
- Hash table: keys are hashed → bucket index → entry stored
- O(1) average put/get/remove when hash spreads well
- O(n) worst case when all keys hash to the same bucket (hash flood attack or poor `hashCode`)
- Java 8+: buckets degrade to **red-black trees** when bucket size exceeds 8 → O(log n) worst case instead of O(n)

```java
Map<String, Integer> wordCounts = new HashMap<>();
wordCounts.put("apple", 1);       // O(1) avg
wordCounts.get("apple");          // O(1) avg
wordCounts.containsKey("apple");  // O(1) avg

// Initial capacity to avoid rehashing
Map<String, Integer> sized = new HashMap<>(1024);  // for known large maps
```

**Load factor (default 0.75):** When 75% full, the map doubles in size (rehash = O(n)). Choosing a lower load factor = faster lookups, more memory waste.

---

### TreeMap / TreeSet
- Backed by a red-black tree (balanced BST)
- O(log n) for all operations: put, get, remove, floor, ceiling, range
- Maintains keys in **sorted order** at all times

```java
TreeMap<Integer, String> sorted = new TreeMap<>();
sorted.put(3, "three");
sorted.put(1, "one");
sorted.put(2, "two");

sorted.firstKey();           // 1 — O(log n)
sorted.lastKey();            // 3 — O(log n)
sorted.floorKey(2);          // 2 — largest key <= 2
sorted.subMap(1, true, 2, true);  // {1,2} subrange — O(log n + k)
```

**When to choose:** You need sorted order, range queries, or floor/ceiling operations. Not for simple key lookups.

---

### PriorityQueue
- Binary min-heap (default: smallest element at head)
- O(log n) insert and remove-min
- O(n) to find an arbitrary element (no index)
- **Does not maintain full sorted order** — only guarantees min is at head

```java
PriorityQueue<Integer> minHeap = new PriorityQueue<>();
minHeap.offer(5);
minHeap.offer(1);
minHeap.offer(3);

minHeap.peek();    // 1 — peek min, O(1)
minHeap.poll();    // 1 — remove min, O(log n)

// Max heap: reverse comparator
PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Comparator.reverseOrder());

// Top-K pattern (keep K largest)
PriorityQueue<Integer> topK = new PriorityQueue<>();  // min-heap of size K
for (int num : numbers) {
    topK.offer(num);
    if (topK.size() > k) topK.poll();  // discard smallest
}
// topK now holds the K largest elements
```

---

### HashSet and LinkedHashSet
- `HashSet`: uniqueness guarantee, O(1) add/contains/remove, **no ordering**
- `LinkedHashSet`: insertion-ordered iteration, O(1) same operations, slightly more memory

```java
Set<String> visited = new HashSet<>();
if (!visited.contains(node)) {
    visited.add(node);
    // process...
}
```

---

### ArrayDeque
- Resizable ring-buffer, the best general-purpose stack/queue
- O(1) push/pop at both ends
- Faster than `LinkedList` for queue/stack use (cache-friendly, no pointer chasing)

```java
Deque<String> stack = new ArrayDeque<>();
stack.push("a");
stack.push("b");
stack.pop();      // "b" — stack behavior

Deque<String> queue = new ArrayDeque<>();
queue.offer("a");
queue.offer("b");
queue.poll();     // "a" — queue behavior
```

---

## Selection Framework

When choosing a collection, evaluate these five axes:

1. **Access pattern** — random read, sequential scan, key lookup, range query?
2. **Mutation pattern** — append-heavy, mid-insertions, frequent deletes?
3. **Ordering requirement** — none, insertion order, sorted order?
4. **Memory constraints** — object overhead, large datasets?
5. **Concurrency requirement** — single-threaded or concurrent?

**Decision table:**

| Need | Choose |
|------|--------|
| Fast key lookup | `HashMap` |
| Sorted key iteration | `TreeMap` |
| Insertion-ordered map | `LinkedHashMap` |
| Unique elements | `HashSet` |
| Top-K / min priority | `PriorityQueue` |
| Ordered stack/queue | `ArrayDeque` |
| Thread-safe map | `ConcurrentHashMap` |
| Synchronized set | `Collections.synchronizedSet()` or `CopyOnWriteArraySet` |

---

## HashMap Deep Notes — What Can Go Wrong

### Mutable Keys Break Lookup
The contract: `hashCode()` and `equals()` must be consistent. If you mutate a key after inserting it, its hash changes, and the map can't find it.

```java
// BROKEN: mutable key
class Tag {
    String name;
    @Override public int hashCode() { return name.hashCode(); }
    @Override public boolean equals(Object o) { return name.equals(((Tag)o).name); }
}

Map<Tag, String> map = new HashMap<>();
Tag t = new Tag("java");
map.put(t, "language");
t.name = "kotlin";           // mutated after insert!
map.get(t);                  // null — hash changed, lost entry!

// FIX: use immutable keys
public final class Tag {
    private final String name;  // final!
    public Tag(String name) { this.name = name; }
    @Override public int hashCode() { return name.hashCode(); }
    @Override public boolean equals(Object o) {
        return o instanceof Tag && name.equals(((Tag) o).name);
    }
}
```

### Proper `equals`/`hashCode` for Custom Keys
```java
public final class UserId {
    private final long id;
    
    public UserId(long id) { this.id = id; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserId)) return false;
        return id == ((UserId) o).id;
    }
    
    @Override
    public int hashCode() {
        return Long.hashCode(id);  // good distribution for long IDs
    }
}
```

---

## Asymptotic Complexity Is Necessary But Not Sufficient

`ArrayList` has O(n) middle insert, `LinkedList` has O(1). Yet `ArrayList` is almost always faster in practice for lists under millions of elements.

Why? **Cache locality.**
- `ArrayList` elements are contiguous → CPU loads a cache line of ~64 bytes, getting multiple elements at once
- `LinkedList` nodes are scattered → each node pointer dereference is a potential cache miss

**Rule of thumb:** Before reaching for `LinkedList` for "O(1) insert", benchmark first. ArrayList wins in most real cases due to cache performance.

---

## Complexity Quick Reference

| Operation | ArrayList | LinkedList | HashMap | TreeMap | PriorityQueue |
|-----------|-----------|-----------|---------|---------|--------------|
| add (end) | O(1)* | O(1) | O(1)* | O(log n) | O(log n) |
| add (middle) | O(n) | O(1)** | — | O(log n) | — |
| get (index) | O(1) | O(n) | O(1)* | O(log n) | — |
| contains | O(n) | O(n) | O(1)* | O(log n) | O(n) |
| remove (by value) | O(n) | O(n) | O(1)* | O(log n) | O(n) |

\* Amortized or average; \*\* Only with cursor held

---

## Learn More
- [Java Collections Framework Overview — Oracle](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/doc-files/coll-overview.html)
- [HashMap and HashCode in Java — Baeldung](https://www.baeldung.com/java-hashmap)
- [Guide to PriorityQueue — Baeldung](https://www.baeldung.com/cs/priority-queue)
- [Choosing the Right Collection — DZone](https://dzone.com/articles/java-collection-performance)
