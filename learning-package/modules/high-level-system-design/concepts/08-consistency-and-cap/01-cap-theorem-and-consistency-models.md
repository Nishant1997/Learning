# CAP Theorem, Consistency Models, and Distributed Consensus

---

## 1. What It Is and the Problem It Solves

The CAP theorem and consistency models explain the fundamental constraints every distributed system faces. Understanding them prevents catastrophic mismatches between what a system guarantees and what your application requires.

**CAP Theorem (Brewer, 2000):**
> In a distributed system that can experience network partitions, you can guarantee at most **two of three properties: Consistency, Availability, and Partition Tolerance.**

Since network partitions are inevitable in any real distributed system, the practical choice is: **during a partition, do you favor Consistency (CP) or Availability (AP)?**

---

## 2. How It Works

### CAP Triangle

```
          Consistency
          (every read sees the
           latest committed write)
               /\
              /  \
             /    \
            /  CA  \    ← CA = no partition tolerance (single node, no distribution)
           /        \
          /____  ____\
        CP         AP

CP: Consistency + Partition Tolerance   → Sacrifice Availability
    When partitioned: some nodes may refuse requests to stay consistent
    Examples: HBase, Zookeeper, etcd (RAFT), Spanner (when consensus not possible)

AP: Availability + Partition Tolerance  → Sacrifice Consistency
    When partitioned: all nodes respond, but data may be stale
    Examples: Cassandra, CouchDB, DynamoDB (eventual consistency mode)
```

### The Practical Reality: It's a Spectrum

CAP is a binary theorem, but real systems operate on a **consistency spectrum** with knobs to tune.

```
Consistency Spectrum:
  STRONG ─────────────────────────────────────── WEAK
  Linearizable → Sequential → Causal → Eventual → Chaos

Strong Consistency (Linearizable):
  - Every operation appears to occur atomically at some point between request and response.
  - All clients see the same total order of operations.
  - Cost: synchronous coordination. High latency. Low availability under partition.
  - Use: leader election, distributed locks, financial ledgers.

Sequential Consistency:
  - All operations appear to happen in some sequential order consistent with the order
    on each individual process (but not necessarily real-time order across processes).
  - Slightly weaker than linearizable — allows reordering across processes if within spec.

Causal Consistency:
  - If operation A causally precedes B (e.g., A publishes a message, B reads it),
    all processes see A before B.
  - Unrelated operations can be seen in different orders by different processes.
  - More available than sequential consistency.
  - Used by: COPS (Cassandra writes), some NewSQL systems.

Read-Your-Own-Writes (RYOW):
  - A process always sees its own writes immediately.
  - Other processes may still see stale data.
  - Most user-facing systems need at least this.
  - Implementation: route reads to the same replica the write went to,
    or track "read-your-write-timestamp" and only return from a replica
    that has caught up to that timestamp.

Monotonic Read Consistency:
  - If a process reads value X, subsequent reads will not return anything older than X.
  - Prevents the weird scenario where a user sees a timeline item, refreshes, and it disappears.

Eventual Consistency:
  - All replicas will converge to the same value *eventually* if updates stop.
  - No guarantee on when — could be milliseconds, could be seconds or minutes.
  - Highest availability.
  - Examples: DNS propagation, Cassandra eventual reads, S3 read-after-write (now strong).
```

### PACELC Model (Extended CAP)

CAP only discusses behavior during a partition. **PACELC** extends this: Even in the absence of a partition (E), there is a tradeoff between **Latency (L)** and **Consistency (C)**.

```
P (partition exists): A vs C
E (else — normal ops): L vs C

System      P → A or C    E → L or C   Description
────────────────────────────────────────
DynamoDB         A              L       Lowest latency, eventual consistency
Cassandra        A              L       High availability, tunable consistency
CRDB/Spanner     C              C       Strong consistency, higher latency
etcd/Zookeeper   C              C       Chooses consistency, won't respond under partition
```

---

### Distributed Consensus

Some operations require all nodes to agree: who is the leader? What was the 42nd transaction? Consensus protocols ensure all nodes agree on a single value despite failures.

#### Raft (More Understandable Paxos Alternative)

```
Roles:
  Leader: handles all client requests, replicates to followers
  Follower: replicate log from leader, redirect clients to leader
  Candidate: when leader heartbeat times out, starts an election

Leader Election:
  1. Follower hasn't heard from leader in election timeout (150–300ms)
  2. Becomes Candidate, increments term, votes for self
  3. Sends RequestVote to all others
  4. If majority vote YES → becomes Leader
  5. Leader sends Append Entries (heartbeat) to reset follower timers

Log Replication:
  Client → Leader
  Leader appends to local log, sends to all followers
  Once majority confirm → Leader commits, responds to client
  Followers commit on next heartbeat

Guarantees:
  - Only one leader per term
  - Elected leader has all committed log entries
  - Committed entries survive any minority node failures
  - Safety: never wrong answer; Liveness: eventually makes progress

Used by: etcd (Kubernetes), CockroachDB, Kafka (KRaft mode), TiKV, HashiCorp Consul
```

#### Paxos (Foundational, Complex)

Paxos (Lamport, 1989) is the original consensus algorithm. It's notoriously difficult to implement and understand correctly (Lamport's own admission). Raft was designed explicitly to be more understandable. Modern systems use Raft or variants. Understanding Paxos at a high level (proposer → acceptors → learners; prepare/accept phases) is sufficient for interviews.

---

### Vector Clocks (Causality Tracking)

```
Problem: clock skew — Server A's clock and Server B's clock differ by 10ms.
         A timestamp alone doesn't tell you causal order.

Vector Clock: Each node maintains a counter per node: [A:3, B:2, C:5]
  - On event: increment own counter
  - On send: include current vector clock
  - On receive: element-wise max of received and own clock, then increment own

Event X: [A:3, B:2]
Event Y: [A:4, B:2]  — Y is causally after X (Y.A > X.A)

Event X: [A:3, B:2]
Event Z: [A:3, B:3]  — Z is causally after X (Z.B > X.B)

Event Y: [A:4, B:2]
Event Z: [A:3, B:3]  — CONCURRENT (neither Y.A>Z.A nor Y.B>Z.B consistently)
                        → conflict, requires merge/application-level resolution

Used by: DynamoDB (version vectors), Riak
```

### CRDTs (Conflict-Free Replicated Data Types)

CRDTs are data structures that can be replicated across nodes and merged automatically without conflicts, regardless of the order of operations.

```
G-Counter (Grow-only counter):
  Each node has its own counter: {nodeA: 5, nodeB: 3, nodeC: 7}
  Total = sum of all = 15
  Merge: element-wise max
  CRDT property: commutative, associative, idempotent

  node A increments → {nodeA: 6, ...}
  node B increments → {nodeB: 4, ...}
  Neither knows about the other → merge: {nodeA: 6, nodeB: 4, nodeC: 7} → 17 ✅

Other CRDTs: LWW-Element-Set, 2P-Set, OR-Set, RGA (text), MV-Register

Used by: Redis CRDT (Enterprise), Riak, collaborative editors (operational transforms / CRDTs),
         distributed counters in Cassandra (counter columns)
```

---

## 3. Available as a Service

| Service | CAP Profile | Notes |
|---------|-------------|-------|
| **etcd** | CP | Kubernetes backing store; Raft consensus; used for leader election, distributed config |
| **Apache ZooKeeper** | CP | Leader election, distributed locks, config; older tech, being replaced by etcd |
| **Amazon DynamoDB** | AP (default) / Strong (opt-in) | Eventual by default; `ConsistentRead=true` for strong consistency |
| **Apache Cassandra** | AP | Tunable: `ONE`, `QUORUM`, `ALL` — higher consistency = lower availability |
| **CockroachDB** | CP | Distributed SQL with Raft; linearizable transactions |
| **Google Spanner** | CP | TrueTime API for external consistency; expensive/slow but correct |
| **Riak** | AP | Eventual consistency; CRDT types built-in |

---

## 4. How to Build From Scratch

### Quorum-Based Read/Write

```
N replicas = 3 (typical)
W = write quorum
R = read quorum
Rule for strong consistency: R + W > N  →  e.g., W=2, R=2 (overlap of 1 guarantees latest)

Write: send to all N; wait for W confirmations → return success
Read:  send to all N; wait for R responses → return latest by timestamp/version

W=3, R=1: strongest writes (all must confirm), fast reads → if any replica fails → unavailable
W=1, R=3: fast writes, strong reads, tolerates up to N-1 write failures
W=2, R=2: balanced — tolerates 1 failure on each side
```

```java
public Object readWithQuorum(String key, int readQuorum) {
    List<CompletableFuture<VersionedValue>> reads = replicas.stream()
        .map(r -> CompletableFuture.supplyAsync(() -> r.get(key)))
        .collect(Collectors.toList());

    List<VersionedValue> responses = waitForAtLeastN(reads, readQuorum);
    // Return the value with the highest version number
    return responses.stream().max(Comparator.comparingLong(VersionedValue::version))
        .map(VersionedValue::value)
        .orElseThrow();
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Stale reads despite quorum** | Clock skew causes old timestamped response to win over newer one | Use logical clocks (Lamport clock, Hybrid Logical Clock) not wall clock |
| **Split brain** | Network partition causes two nodes to both believe they're the leader | Fencing tokens; STONITH (Shoot The Other Node In The Head); require quorum for leadership |
| **Read-after-write inconsistency** | User writes to primary, immediately reads from lagged replica | RYOW: route user's own reads to primary or track write timestamp |
| **QUORUM with failures** | W=2, R=2, N=3; one replica down → reads and writes both require 2/2 operational nodes | Sloppy quorum (Dynamo): temporarily write to any available nodes; repair on recovery |
| **Hinted Handoff missed** | Cassandra stores "hints" for down node; if down too long, hints expire → divergence | Monitor node downtime; anti-entropy (Merkle tree reconciliation); manual repair |
| **Consensus livelock** | Two Raft candidates keep splitting votes | Randomized election timeout prevents simultaneous re-elections |

---

## 6. Interview Tradeoff Q&A

**Q: Which is more important — consistency or availability?**
> It depends entirely on the domain. For financial transactions, inventory management, or anything where two parties must agree on a shared truth: choose consistency (CP). Stale data in a bank transfer = money created or lost — catastrophic. For social media timelines, shopping cart visibility, user preferences: availability matters more. A user seeing a slightly stale news feed is acceptable; the app being down is not. Most real systems partition their data: financial core = CP; user-facing catalog = AP.

**Q: How does Cassandra handle consistency? What is QUORUM?**
> Cassandra is masterless with N replicas (N configured per table, typically 3). On a read or write, you choose the consistency level: `ONE` (one replica must respond — fast, potentially stale), `QUORUM` (majority = N/2+1 must respond — balanced), `ALL` (all must respond — strong but lowest availability). For N=3: QUORUM=2. If R+W > N, you're guaranteed at least one node in common between reads and writes, ensuring strong consistency. The tradeoff: higher consistency = higher latency and lower availability (more nodes must respond before request completes).

**Q: What is the difference between eventual consistency and strong consistency? Give a real example.**
> Strong consistency: after a write succeeds, any subsequent read by any node returns that value. Example: bank balance. You transfer $1000. Your next `GET /balance` must show the new balance. Old balance is wrong and harmful. Eventual consistency: after a write, replicas will converge *eventually*. Before convergence, reads may return stale data. Example: a YouTube like count. If one user sees 10,000 likes and another sees 9,999 due to replication lag — no one is harmed. Convergence happens in milliseconds to seconds. Eventual consistency enables higher availability and lower write latency.

**Q: How does the Raft consensus algorithm ensure safety?**
> Raft's safety guarantee: at most one leader per term, and any elected leader has all committed log entries. This comes from the election rule: a candidate only wins election if its log is at least as up-to-date as the majority's logs (compared by (term, index)). Committed log entries were replicated to a majority. The new leader must have gotten votes from a majority. Therefore, the new leader's majority must overlap with the commit majority — it already has all committed entries. This prevents any elected leader from missing committed data.

---

## 7. When NOT to Use These Concepts to Over-Engineer

- **Eventual consistency everywhere**: some data must be strongly consistent (money, inventory for sold items). Don't choose eventual consistency for everything just because it's simple or highly available. Match consistency level to business requirement.
- **Adding Raft/consensus when a single primary-replica is enough**: Raft adds complexity. For most services, a single Postgres primary with one synchronous replica + automated failover (Patroni, RDS Multi-AZ) is simpler and sufficient.
- **CRDT for all shared state**: CRDTs are specialized data structures for specific patterns (counters, sets, text). Most application state is not naturally CRDT-friendly. Standard optimistic locking or single-source-of-truth is simpler for most data.
