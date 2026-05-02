# Problems: Interview Engineering Playbook

## Problem 1 (Hard): 45-Minute Timed Mock Interview

**Type:** Interview Simulation

**Problem Statement:**
You have 45 minutes. Solve this while explaining your reasoning:

**"Design a Rate Limiter"**

Your interviewer is listening for:
1. **Problem clarification** (first 5 min)
   - Per user or per IP?
   - Hard cutoff or soft?
   - Time window (sliding or fixed)?
   
2. **Solution architecture** (first 15 min)
   - Data structure choice (token bucket, sliding window, etc.)
   - Concurrency safety
   - Storage (in-memory vs Redis)

3. **Implementation** (next 15 min)
   - Write pseudocode or actual code
   - Handle edge cases

4. **Scale discussion** (last 10 min)
   - How many requests/second?
   - Distributed across servers?
   - What breaks at 1M RPS?

---

## Problem 2 (Hard): System Design at Scale - Cache Invalidation

**Type:** System Design

**Problem Statement:**
Design cache invalidation for a microservices mesh with 50 services:

**Scenario:**
- 50 microservices
- Each service caches data from 3-5 other services
- Cache TTL: 5 minutes (stale data unacceptable for critical paths)
- When a service updates, cached copies everywhere become stale

**Questions:**
1. How does service A notify services B, C, D of its data change?
2. What if notification is lost?
3. How to prevent cache stampede (all services request on expiry)?
4. Design using pub-sub (Kafka, Redis)

**Tradeoffs to discuss:**
- Consistency vs latency: immediate invalidation vs eventual consistency?
- Push model (service notifies) vs pull model (background refresh)?
- In-memory cache vs distributed cache?

---

## Problem 3 (Hard): Code Review Exercise

**Type:** Production Code Review

**Problem Statement:**
Review this Pull Request and identify issues:

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    @Autowired private UserService service;
    @Autowired private UserRepository repo;
    @Autowired private CacheManager cache;
    
    private static final List<User> ALL_USERS = new ArrayList<>();
    
    @PostMapping("/register")
    public ResponseEntity<User> register(@RequestBody User user) {
        service.validate(user);
        User saved = repo.save(user);
        ALL_USERS.add(saved);  // ISSUE 1: Static list for caching is wrong
        cache.invalidate("users");
        return ResponseEntity.ok(saved);
    }
    
    @GetMapping("/{id}")
    public User getUser(@PathVariable Long id) {
        // ISSUE 2: No error handling
        return repo.findById(id).get();  // Throws if not found
    }
    
    @GetMapping
    public List<User> getAllUsers() {
        // ISSUE 3: N+1 query problem
        List<User> users = repo.findAll();
        for (User u : users) {
            u.setRoles(roleRepo.findByUserId(u.getId()));
        }
        return users;
    }
    
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        // ISSUE 4: Race condition
        User user = repo.findById(id).orElseThrow();
        service.validateDeletion(user);  // Takes 2 seconds
        repo.deleteById(id);  // User was modified between validation and delete
    }
}
```

Find all issues and propose fixes:
1. Missing null checks
2. Race conditions
3. SOLID violations
4. Performance problems
5. Security concerns

---

## Problem 4 (Hard): Incident Timeline Reconstruction

**Type:** Production Incident Analysis

**Problem Statement:**
Given metrics and logs from an outage, reconstruct what happened:

**Timeline:**
```
14:00:00 - All systems normal
          CPU: 20%, Memory: 40%, Latency p99: 45ms

14:05:00 - Traffic spike (DDoS-like pattern)
          CPU: 90%, Memory: 60%, Latency p99: 500ms
          ERROR: 5000 requests/sec rejected

14:06:30 - Circuit breaker opens to database
          Logs show: "Connection pool exhausted"
          All DB queries timeout

14:07:00 - Service restarts (automated)
          But traffic still high

14:08:00 - Service crashes
          OOMException in thread pool

14:09:00 - Manual intervention: rate limiting enabled
          Traffic dropped to 2000 req/sec

14:10:00 - System recovers
          Back to normal
```

Questions:
1. What was the root cause?
2. When should the first alarm have fired?
3. Design mitigations at each layer:
   - Load balancer (rate limit)
   - Application (circuit breaker)
   - Infrastructure (autoscaling)

---

## Problem 5 (Hard): Consistency vs Availability Tradeoff

**Type:** Architecture Decision

**Problem Statement:**
You're designing payment confirmation for a bank:

**Scenario:**
- User initiates transfer: Account A → Account B
- System must atomically:
  - Debit A
  - Credit B
  - Log transaction
- Accounts might be in different data centers

**Tradeoff:**
- **Strong Consistency:** Both A and B updated atomically or both fail
  - Cost: all accounts in one DB, latency, no sharding
  - Benefit: guaranteed correctness

- **Eventual Consistency:** Debit A immediately, credit B eventually
  - Cost: temporary inconsistency (moments where money disappears)
  - Benefit: 100% availability, sharding possible

**Your decision:**
1. Which model for payments?
2. How to handle failures (debit succeeds, credit fails)?
3. How to reconcile inconsistencies?

---

## Problem 6 (Hard): Technical Debt vs New Feature (Leadership)

**Type:** Engineering Judgment

**Problem Statement:**
Your team is deciding priorities:

**Option A: Refactor (2 sprints)**
- Current code: deeply nested 500-line methods
- Tech debt interest: 20% slower development velocity
- Risk: if not done, productivity drops quarterly

**Option B: New Feature (2 sprints)**
- Market competition: feature needed for new customers
- Revenue impact: $2M/year if shipped

**Your recommendation:**
1. How do you frame this to product/leadership?
2. Propose compromise (incremental refactoring)?
3. Metrics to track tech debt health

---

## Solutions Checklist

- [ ] Problems clarified before jumping to solution
- [ ] Tradeoffs explicitly discussed
- [ ] Code issues identified with impact
- [ ] Incident root cause clear and preventable
- [ ] Decision justified with reasoning
- [ ] Scaling limitations acknowledged
