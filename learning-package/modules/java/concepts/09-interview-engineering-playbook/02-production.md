# Interview Engineering Playbook — Code Review and Production Engineering Signals

---

## What Distinguishes Exceptional Engineers in Code Review

Code review is where senior engineers transmit standards to the entire team. How you review code reveals your engineering maturity as much as what you write.

---

## Code Review: What to Look For

### Level 1 Review (Junior): Correctness

Does the code do what it says?

```java
// Bug: loop uses wrong comparison (< instead of <=)
for (int i = 0; i < arr.length - 1; i++) {
    // missing last element
}

// Fix:
for (int i = 0; i <= arr.length - 1; i++) {
// or simply:
for (int i = 0; i < arr.length; i++) {
```

---

### Level 2 Review (Mid): Readability and Intent

Does the code communicate intent clearly?

```java
// Hard to read: what does this do?
Map<String, List<Item>> m = new HashMap<>();
for (Item i : items) {
    m.computeIfAbsent(i.getC(), k -> new ArrayList<>()).add(i);
}

// Clear: intent is explicit
Map<String, List<Item>> itemsByCategory = new HashMap<>();
for (Item item : items) {
    itemsByCategory
        .computeIfAbsent(item.getCategory(), ignored -> new ArrayList<>())
        .add(item);
}
```

---

### Level 3 Review (Senior): Failure Modes and Edge Cases

What happens when this breaks?

```java
// Fragile: what if userService.findById() returns null?
public Order getOrderForUser(String userId) {
    User user = userService.findById(userId);
    return orderService.getActiveOrder(user.getId());   // NPE if user not found
}

// Better: handle the missing case explicitly
public Order getOrderForUser(String userId) {
    User user = userService.findById(userId)
        .orElseThrow(() -> new UserNotFoundException(userId));
    return orderService.getActiveOrder(user.getId());
}
```

---

### Level 4 Review (Staff): Systemic Risk and Future Maintenance

Will this choice cause problems at scale or across teams?

```java
// Design smell: this service is doing too many things
// Hard to test, hard to change, growing forever
public class UserService {
    public User createUser(UserRequest req) { ... }
    public void sendWelcomeEmail(User user) { ... }   // email logic here?
    public void assignDefaultPermissions(User user) { ... }
    public void createUserAuditLog(User user) { ... }
    // 2000 lines...
}

// Feedback: "The email sending and audit logging don't belong in UserService.
//            Over time this class will accumulate all user-adjacent logic.
//            Consider extracting into UserCreationOrchestrator or using
//            domain events to decouple the side effects."
```

---

## War Story: What Code Review Actually Prevented

### Pre-review code (production intent):
```java
// Developer's intent: collect all results in parallel
public List<ProcessResult> processAll(List<Order> orders) {
    List<ProcessResult> results = new ArrayList<>();
    orders.parallelStream().forEach(order -> {
        results.add(processOrder(order));   // BUG: not thread-safe!
    });
    return results;
}
```

`ArrayList` is not thread-safe. Under parallel stream, concurrent `add()` calls corrupt the internal array. Reviews caught this before it reached production — it would have manifested as silent data loss.

**Fix:**
```java
public List<ProcessResult> processAll(List<Order> orders) {
    return orders.parallelStream()
        .map(this::processOrder)    // map is safe: each thread has own result
        .collect(Collectors.toList());  // terminal collector is thread-safe
}
```

---

## Production Problem-Solving: Structured Investigation

When something breaks in production, the worst thing you can do is make random changes hoping to fix it. Structured investigation prevents making things worse.

### The 5-Step Production Investigation

```
1. OBSERVE     — what is actually broken? (metrics, logs, alerts)
2. HYPOTHESIZE — what could cause this? (top 3 theories)
3. VERIFY      — find evidence for or against each theory
4. FIX         — targeted fix for confirmed root cause
5. VALIDATE    — verify fix resolved the issue; add monitoring
```

**Example: Service suddenly slow under load**

```
OBSERVE: Average latency 50ms → 800ms when concurrent requests > 500

HYPOTHESIZE:
  (1) Lock contention under high concurrency
  (2) Database connection pool exhaustion
  (3) GC pause spikes

VERIFY:
  (1) jstack → many threads BLOCKED on same lock → confirmed lock contention
  (2) DB pool metrics: max active = 10, queue depth = 490 → also a factor
  (3) GC logs: no unusual Full GC → ruled out

FIX:
  Reduce synchronized scope so it's not locked during DB calls
  Increase DB pool max connections to 50

VALIDATE:
  Deploy, load test to 600 concurrent, latency returns to 60ms, no BLOCKED threads
```

---

## What Interviewers Mean When They Ask "Tell Me About a Hard Problem"

They want to see:
1. **Technical depth**: what made it actually hard?
2. **Structured thinking**: how did you approach it?
3. **Outcome ownership**: what did you do, specifically?
4. **Lessons learned**: what changed after?

**Strong answer structure:**
```
Situation: "Our payment service had an intermittent timeout issue affecting 0.1% of requests."
Task: "I was asked to investigate and fix it."
Action: "I enabled JFR, correlated the timeouts with lock wait events, traced it to a singleton
         cache being updated under a coarse lock that blocked 500ms every 5 minutes."
Result: "Replaced with ConcurrentHashMap.computeIfAbsent() — contention disappeared,
         timeout rate dropped to 0%, and we saved ~$2K/month in retry infrastructure."
Insight: "Learned that even 'cheap' operations under a shared lock compound under load."
```

---

## Patterns That Signal Strong Production Engineering Instincts

| Pattern | Signal |
|---------|--------|
| Bounded everything (queues, caches, pools) | Knows unbounded resources fail at scale |
| Logging at boundaries with request IDs | Knows debugging distributed systems is hard |
| Timeouts on every external call | Has seen hung threads from non-responsive dependencies |
| Idempotency on retryable operations | Knows retries happen; knows they should be safe |
| Feature flags for risky deploys | Has shipped bugs; wants rollback capability |
| Monitoring before deploying, not after | Knows observability must be designed in, not bolted on |

---

## Realistic System Design Scoring

Interviewers look for reasoning more than perfect answers. These demonstrate senior thinking:

- Asking "what does failure look like here?" before proposing solutions
- Noting "this is a tradeoff between consistency and availability"
- Saying "I'd start with this simple approach and add complexity only if metrics show we need it"
- Flagging "this component is a single point of failure; in production I'd want..."
- Admitting "I haven't worked with X directly, but I reason that..."

The last one is a green flag — engineers who are honest about knowledge gaps are trustworthy.
