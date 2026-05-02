# Kafka Deep Dive — Topics, Partitions, Consumer Groups, Offsets, Compaction, Exactly-Once

---

## 1. What It Is and the Problem It Solves

Apache Kafka is a **distributed, fault-tolerant, high-throughput event streaming platform**. It was designed at LinkedIn to handle hundreds of billions of events per day — activity tracking, log aggregation, metrics pipelines, and more.

The core insight: treat events as a **durable, replayable log** rather than ephemeral messages. This unlocks patterns that traditional queues cannot support:
- New services can "catch up" from any point in history
- Multiple services consume the same event stream independently
- Event sourcing and CQRS become natural
- Exactly-once processing with Kafka Streams

---

## 2. How It Works

### Fundamental Architecture

```
Kafka Cluster (3 brokers)
  ┌─────────────────────────────────────────────────────────┐
  │  Broker 0          Broker 1          Broker 2           │
  │  ───────────────   ───────────────   ───────────────    │
  │  orders P0(L)      orders P1(L)      orders P2(L)       │
  │  orders P1(R)      orders P2(R)      orders P0(R)       │
  │  payments P0(L)    payments P1(L)    payments P0(R)     │
  └─────────────────────────────────────────────────────────┘
  L = Leader partition  R = Replica partition

ZooKeeper (pre-Kafka 3.x) / KRaft (Kafka 3.3+):
  - Manages broker metadata, topic configs, leader election
  - KRaft (Kafka Raft) removes ZooKeeper dependency
```

### Topic and Partition Deep Dive

```
Topic: "order-events"   (partitions=3, replication-factor=2)

Partition 0 (physical segment on disk):
  Offset: 0       1       2       3       4   ...
  Data:  [msg]   [msg]   [msg]   [msg]   [msg]
  Key:    "123"   "456"   "789"   "123"   "456"

  ↑ Append-only log. Once written, offsets are immutable.
  ↑ Reads are sequential from disk → OS page cache → very fast

Key-based partitioning:
  hash("orderId=123") % 3 = 0  → always goes to P0
  hash("orderId=456") % 3 = 1  → always goes to P1
  null key → round-robin across partitions

Why keys matter:
  - All events for "orderId=123" go to P0
  - Single consumer reads P0 → processes order 123's events in order
  - Ordering guarantee: within a partition, not across partitions
```

### Producer Configuration

```java
Properties props = new Properties();
props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "kafka1:9092,kafka2:9092");
props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

// Durability: acks=all means leader + all in-sync replicas acknowledge
// acks=0 (fire and forget), acks=1 (leader only), acks=all (safest)
props.put(ProducerConfig.ACKS_CONFIG, "all");

// Retries: retry on transient errors
props.put(ProducerConfig.RETRIES_CONFIG, 3);

// Idempotent producer: exactly-once delivery per partition (no duplicates on retry)
props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

// Batching for throughput
props.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);         // 16KB batch
props.put(ProducerConfig.LINGER_MS_CONFIG, 5);              // Wait 5ms to fill batch
props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "snappy"); // Compress batches

KafkaProducer<String, OrderEvent> producer = new KafkaProducer<>(props);

// Send with callback
producer.send(
    new ProducerRecord<>("order-events", order.getId().toString(), orderEvent),
    (metadata, exception) -> {
        if (exception != null) {
            log.error("Failed to send", exception);
        } else {
            log.debug("Sent to partition={} offset={}", metadata.partition(), metadata.offset());
        }
    }
);
```

### Consumer Groups and Partition Assignment

```
Topic "order-events" (3 partitions: P0, P1, P2)

Consumer Group "payment-service" (2 consumers):
  Consumer A → reads P0, P1
  Consumer B → reads P2
  (Kafka rebalances partitions across group members)
  Rule: 1 partition can only be assigned to 1 consumer per group

Consumer Group "analytics-service" (1 consumer):
  Consumer C → reads P0, P1, P2 (solo reads all)

Consumer Group "fraud-service" (4 consumers):
  Consumer D → P0
  Consumer E → P1
  Consumer F → P2
  Consumer G → idle (no partition available; max parallelism = partition count)

→ Adding partitions = increasing max parallelism per consumer group
→ Cannot reduce partitions after creation (only increase)
```

### Offsets and Retention

```java
// Consumer offset management
Properties consumerProps = new Properties();
consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "payment-service");
consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"); // Start from beginning
// "latest" = only new messages; "earliest" = replay from start

// Disable auto-commit for manual control (at-least-once)
consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

KafkaConsumer<String, OrderEvent> consumer = new KafkaConsumer<>(consumerProps);
consumer.subscribe(List.of("order-events"));

while (true) {
    ConsumerRecords<String, OrderEvent> records = consumer.poll(Duration.ofMillis(100));
    for (ConsumerRecord<String, OrderEvent> record : records) {
        processOrder(record.value());
    }
    // Commit after processing batch (at-least-once: process then commit)
    consumer.commitSync();
    // Use commitAsync() for higher throughput (fire-and-forget commit)
}

// Retention: messages stay for retention.ms (default 7 days) regardless of consumption
// Consumers can replay by seeking to any offset:
consumer.seek(new TopicPartition("order-events", 0), 0); // Seek to beginning of P0
```

### Log Compaction

```
Normal retention: delete messages after 7 days
Log compaction: keep the LATEST value per key, indefinitely

Use case: rebuilding state from Kafka (e.g., user profile "current state")

Compacted topic "user-profiles":
Before compaction:
  Offset 0: key=user:123, value={name:"Alice"}
  Offset 1: key=user:456, value={name:"Bob"}
  Offset 2: key=user:123, value={name:"Alice Smith"}  // Update
  Offset 3: key=user:456, value=null                  // Tombstone = delete

After compaction:
  Offset 2: key=user:123, value={name:"Alice Smith"}  // Latest state kept
  (user:456 deleted — tombstone removes it)

→ A new consumer can read the compacted topic to rebuild full state
→ Like a changelog / CDC stream of current values
```

### Exactly-Once Semantics (Kafka Transactions)

```java
// Enable transactional producer
props.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "order-processor-1");
props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
producer.initTransactions();

// Read-process-write loop with transactions (read from one topic, write to another atomically)
consumer.subscribe(List.of("orders-raw"));

while (true) {
    ConsumerRecords<String, Order> records = consumer.poll(Duration.ofMillis(100));
    
    producer.beginTransaction();
    try {
        for (ConsumerRecord<String, Order> record : records) {
            EnrichedOrder enriched = enrich(record.value());
            producer.send(new ProducerRecord<>("orders-enriched", record.key(), enriched));
        }
        // Atomically commit offsets + produced messages
        producer.sendOffsetsToTransaction(getOffsets(records), consumer.groupMetadata());
        producer.commitTransaction();
    } catch (Exception e) {
        producer.abortTransaction();
    }
}
// Consumer must use: isolation.level=read_committed to only see committed messages
```

---

## 3. Available as a Service

| Service | Notes |
|---------|-------|
| **Amazon MSK** | Managed Apache Kafka; IAM auth; VPC; no ZooKeeper management |
| **Confluent Cloud** | Fully managed Kafka with Schema Registry, ksqlDB, Connectors |
| **Azure Event Hubs** | Kafka-compatible API; pay per throughput unit; serverless tier |
| **Google Pub/Sub** | Not Kafka-compatible but similar semantics; Pub/Sub Lite for order |
| **Redpanda** | Kafka API-compatible, C++ implementation; 10x lower latency; no ZooKeeper |
| **WarpStream** | Kafka-compatible; S3 as storage layer; near-zero infrastructure cost |
| **Self-hosted Kafka** | Full control; requires operational expertise; use Strimzi for K8s |

---

## 4. How to Build From Scratch (Kafka Streams)

### Real-Time Aggregation with Kafka Streams

```java
// Word count stream example (canonical Kafka Streams pattern)
StreamsBuilder builder = new StreamsBuilder();

KStream<String, String> textLines = builder.stream("text-input");
KTable<String, Long> wordCounts = textLines
    .flatMapValues(line -> Arrays.asList(line.toLowerCase().split("\\s+")))
    .groupBy((key, word) -> word)
    .count(Materialized.as("word-counts-store"));  // State store for queries

wordCounts.toStream().to("word-counts-output", Produced.with(Serdes.String(), Serdes.Long()));

KafkaStreams streams = new KafkaStreams(builder.build(), props);
streams.start();

// Query local state store
ReadOnlyKeyValueStore<String, Long> store = 
    streams.store(StoreQueryParameters.fromNameAndType("word-counts-store", QueryableStoreTypes.keyValueStore()));
Long count = store.get("java");  // Get current count for word "java"
```

### Kafka Connect — Database CDC Source

```json
// Debezium Postgres source connector config
{
  "name": "postgres-source-connector",
  "config": {
    "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
    "database.hostname": "postgres-host",
    "database.port": "5432",
    "database.dbname": "orders",
    "database.user": "debezium",
    "database.password": "${file:/secrets.properties:db.password}",
    "table.include.list": "public.orders,public.order_items",
    "topic.prefix": "cdc",
    "publication.autocreate.mode": "filtered",
    "plugin.name": "pgoutput"
  }
}
// Produces: cdc.public.orders topic with all inserts/updates/deletes
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Consumer rebalance storms** | Consumers joining/leaving triggers partition reassignment; during rebalance, consumption pauses | Use static group membership (`group.instance.id`); tune `session.timeout.ms` and `heartbeat.interval.ms`; incremental cooperative rebalance (Kafka 2.4+) |
| **Unclean leader election** | Broker dies; out-of-sync replica is the only available, elected as leader → message loss | `unclean.leader.election.enable=false` (default); accept unavailability over data loss |
| **Consumer falling behind** | Slow processing → lag grows → messages expire before consumed (if retention short) | Monitor lag via `kafka-consumer-groups.sh` or Prometheus; scale consumers; increase retention; alert on lag > N |
| **Schema drift** | Producer sends V2 schema, consumer expects V1 → deserialization exception | Use Confluent Schema Registry with Avro/Protobuf; enforce backward/forward compatibility rules |
| **Disk full on broker** | High-throughput topics, insufficient retention config → disk fills | Monitor disk usage; set retention.bytes per topic; tiered storage (Confluent) offloads old segments to S3 |
| **Out-of-order messages** | Retried messages land after newer messages (if max.in.flight > 1 without idempotence) | `enable.idempotence=true` prevents duplicates + restores ordering; `max.in.flight.requests.per.connection=1` for strict ordering without idempotence |
| **Thundering herd on startup** | Multiple consumer instances all join at once → large rebalance | Stagger consumer startup; static membership with cooperative rebalance reduces disruption |

---

## 6. Interview Tradeoff Q&A

**Q: How does Kafka guarantee ordering?**
> Kafka guarantees ordering **within a partition**. Messages with the same key always go to the same partition (via hash of key), so all events for `orderId=123` are in partition order. The consumer reading that partition sees them in order. Across partitions, there is no ordering guarantee. If you need total ordering, use a single-partition topic — but that eliminates all horizontal scalability. In practice, you design keys so that "things that must be ordered relative to each other share a partition" (order events by order ID, not global total order).

**Q: What is the difference between Kafka consumer lag and retention period, and why does it matter?**
> **Consumer lag** = how far behind the consumer is from the latest offset. **Retention period** = how long Kafka keeps messages (default 7 days). If consumer lag grows and the consumer falls behind the retention window, messages are deleted before they're consumed — **data loss for that consumer group**. The solution: alert on consumer lag exceeding a threshold; increase retention for critical topics; ensure consumer capacity matches producer throughput. A common architecture mistake is setting short retention (1 day) on a high-value event stream.

**Q: When would you use Kafka vs Amazon SQS?**
> **Use SQS when**: you need simple task dispatch (competing consumers, one message processed by one consumer, no replay needed), serverless/auto-scale is important, and you want zero operational overhead. **Use Kafka when**: multiple independent consumer groups need to process the same events, you need replay capability (new service catching up, reprocessing after a bug fix), you need event sourcing / audit log, you need stream processing (Kafka Streams / ksqlDB), or throughput exceeds millions/second. Kafka is a commit log; SQS is a work queue. Many architectures use both: Kafka for the event backbone, SQS for specific task queues.

**Q: How does Kafka exactly-once delivery work?**
> Exactly-once in Kafka requires three components working together: (1) **Idempotent producer**: each producer gets a producer ID; the broker deduplicates retried sends within a session. (2) **Kafka transactions**: the producer wraps reads + writes in an atomic transaction; either all writes commit or none do. (3) **read_committed isolation** on consumers: consumers skip uncommitted messages. Together, this gives exactly-once processing in the "read from Kafka, process, write to Kafka" pattern (Kafka Streams). For writes to external systems (DB, API), Kafka cannot guarantee exactly-once — you need application-level idempotency there.

---

## 7. When NOT to Use Kafka

- **For request-response**: Kafka is not a request-reply system. Use gRPC or HTTP. Kafka-based RPC is complex (reply topic per caller) and adds significant latency.
- **For very low-latency pub/sub (<1ms)**: Kafka has higher latency than NATS or Redis Pub/Sub due to its durability guarantees (disk write, replication). If you need sub-millisecond fan-out, NATS is better.
- **For small scale / simple task queues**: operational complexity of a Kafka cluster (or managed Kafka cost) is not justified for <10K messages/day. SQS is simpler and cheaper.
- **For long-lived stateful workflows**: Kafka tracks "which offset did I process?" — not "which step in a multi-step workflow is this request at?" Use Temporal, Saga orchestration, or Step Functions for long-running workflows.
