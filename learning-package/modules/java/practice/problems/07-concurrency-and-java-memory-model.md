# Problems: Concurrency and Java Memory Model

## Problem 1 (Easy): Identify the Race Condition

**Type:** Fundamentals

**Problem Statement:**
Find the bug:

```java
public class Counter {
    private int count = 0;
    
    public void increment() {
        count++;  // ← RACE CONDITION
    }
    
    public int getCount() {
        return count;
    }
}

// Usage
Counter c = new Counter();
new Thread(() -> { for (int i = 0; i < 1000; i++) c.increment(); }).start();
new Thread(() -> { for (int i = 0; i < 1000; i++) c.increment(); }).start();
Thread.sleep(100);
System.out.println(c.getCount());  // Expected: 2000, Actual: ?
```

**Why it breaks and how to fix it.**

---

## Problem 2 (Medium): Deadlock Detection and Prevention

**Type:** Production Issue + Interview

**Problem Statement:**
Your service occasionally hangs. Thread dump reveals:

```
"payment-thread-1" BLOCKED on AccountLock (0x123)
  waiting to lock InventoryLock (0x456)

"inventory-thread-2" BLOCKED on InventoryLock (0x456)
  waiting to lock AccountLock (0x123)

DEADLOCK DETECTED
```

Questions:
1. Why did deadlock occur?
2. How do payment and inventory services interact?
3. Design a fix using consistent lock ordering
4. Implement using `ReentrantLock.tryLock(timeout)`

---

## Problem 3 (Medium): Producer-Consumer with BlockingQueue

**Type:** System Design

**Problem Statement:**
Design a thread-safe event processing pipeline:

```
[Producer threads]  --- (events queue) ---  [Consumer threads]
```

Requirements:
- Producers push events (blocking if full)
- Consumers pull and process (blocking if empty)
- Shutdown cleanly without losing events

```java
BlockingQueue<Event> queue = new LinkedBlockingQueue<>(1000);

// Producer thread
new Thread(() -> {
    for (Event e : events) {
        queue.put(e);  // blocks if full
    }
}).start();

// Consumer threads
for (int i = 0; i < 5; i++) {
    new Thread(() -> {
        Event e;
        while ((e = queue.poll(1, TimeUnit.SECONDS)) != null) {
            process(e);
        }
    }).start();
}
```

---

## Problem 4 (Hard): Design Thread-Safe Lazy Singleton

**Type:** Interview + Production

**Problem Statement:**
Implement lazy singleton that:
- Initializes only on first use
- Is thread-safe
- Has minimal synchronization overhead

```java
// Different levels:

// Level 1: Simple but slow
public synchronized static Singleton getInstance() { }

// Level 2: Double-checked locking (requires understanding)
// Level 3: Class loader trick (elegant)
// Level 4: Enum singleton (modern Java)
```

Show all approaches, discuss tradeoffs.

---

## Problem 5 (Medium): ConcurrentModificationException

**Type:** Catch-the-Bug

**Problem Statement:**
Why does this crash?

```java
List<String> list = new ArrayList<>();
list.addAll(Arrays.asList("a", "b", "c"));

for (String s : list) {
    if (s.equals("b")) {
        list.remove(s);  // ← ConcurrentModificationException!
    }
}
```

Fix it three ways:
1. Iterator.remove()
2. Collect to remove and retry
3. Use CopyOnWriteArrayList

---

## Problem 6 (Hard): Design Thread Pool with Custom Rejection Policy

**Type:** System Design

**Problem Statement:**
Implement a task executor for a payment service:

```java
// Requirements:
// 1. Fixed thread pool (10 threads)
// 2. Bounded queue (1000 tasks max)
// 3. Reject new tasks if queue full (need strategy)
// 4. Track metrics: submitted, completed, rejected

ThreadPoolExecutor executor = new ThreadPoolExecutor(
    10, 20,                              // core, max threads
    60, TimeUnit.SECONDS,                // keep-alive
    new LinkedBlockingQueue<>(1000),     // queue
    new CustomRejectionPolicy());        // on overflow
```

Questions:
1. When do extra threads spawn?
2. What happens when queue is full?
3. Design metrics tracking
4. Implement graceful shutdown

---

## Problem 7 (Hard): Java 21 Virtual Threads vs Platform Threads

**Type:** Modern Java + Interview

**Problem Statement:**
Compare behavior:

```java
// Platform threads (traditional)
ExecutorService executor = Executors.newFixedThreadPool(10);
for (Task t : tasks) {
    executor.submit(() -> t.handle());  // 10 threads, rest queue
}

// Virtual threads (Java 21)
try (var scope = Executors.newVirtualThreadPerTaskExecutor()) {
    for (Task t : tasks) {
        scope.submit(() -> t.handle());  // millions of virtual threads!
    }
}
```

Questions:
1. Why virtual threads don't block?
2. When are they beneficial (I/O vs CPU)?
3. Costs of context-switching tradeoff

---

## Solutions Checklist

- [ ] Race conditions articulated
- [ ] Synchronization mechanisms justified
- [ ] Deadlock prevention strategy clear
- [ ] Thread-safety verified
- [ ] Shutdown semantics correct
