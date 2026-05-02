# Message Queues vs Streams — SQS, RabbitMQ, Kafka, and Delivery Guarantees

---

## 1. What It Is and the Problem It Solves

Synchronous request-response between services creates tight coupling: the caller must wait, and if the called service is down, the call fails. Asynchronous messaging decouples producers from consumers.

```
Synchronous (coupled):
  Order Service ──POST /charge──→ Payment Service
      (waits 500ms...)         Payment is down? Order fails.
      ←── 200 OK ────────────

Asynchronous (decoupled):
  Order Service ──→ [order.created] message → Queue
                                               ↓
                                  Payment Service (processes when ready)
  Order returns 202 Accepted immediately. Retry if Payment is down.
```

**Message queue vs stream:**
- **Queue**: Each message is processed by exactly one consumer. Message is deleted after ack. Think task dispatch (email job, resize image).
- **Stream**: Messages are durably stored. Multiple consumer groups can read independently. Think event log (all orders, all clicks).

---

## 2. How It Works

### Message Queue Model (SQS / RabbitMQ)

```
Producer ──→ [Queue] ──→ Consumer 1 (ACKs, message deleted)
                   ╚──→ Consumer 2 (next in line, not the already-acked one)

Key properties:
  - Competing consumers: scale horizontally by adding consumers
  - At-least-once delivery: message redelivered if no ACK within visibility timeout
  - Dead letter queue (DLQ): after N failed retries, route to DLQ for investigation
```

**SQS Visibility Timeout:**
```
Consumer reads message → message becomes "invisible" (not delivered to others)
Consumer processes (e.g., 30s)
If ACKed (deleted) within timeout → gone forever
If NOT ACKed within timeout → message becomes visible again → redelivered
→ "At-least-once": set visibility timeout > max processing time
→ Idempotent consumers required: processing same message twice must be safe
```

### Pub/Sub Model (SNS + SQS Fan-Out / RabbitMQ Exchange)

```
Order Placed Event
       ↓
   [SNS Topic]
    /   |   \
   ↓    ↓    ↓
 [SQS  [SQS  [SQS
  Email] Inventory] Analytics]
  Queue  Queue      Queue
```

Each subscriber maintains their own queue; all receive every message independently.

### Stream Model (Kafka)

```
Topic: "orders"  (retention: 7 days, regardless of consumption)

  Partition 0: msg1 → msg4 → msg7 → ...
  Partition 1: msg2 → msg5 → msg8 → ...
  Partition 2: msg3 → msg6 → msg9 → ...

Consumer Group A (Email Service):    Consumer A1 reads P0, Consumer A2 reads P1+P2
Consumer Group B (Analytics Service): Consumer B1 reads P0+P1+P2 (single instance)

Offsets:
  Group A offset: P0=msg4 (consumed up to), P1=msg5, P2=msg6
  Group B offset: P0=msg7, P1=msg8, P2=msg9

→ Consumer Group A and B progress INDEPENDENTLY
→ Replaying Group B doesn't affect Group A
→ Adding new Consumer Group C can replay from offset 0 (from 7 days ago)
```

### Delivery Guarantees

| Guarantee | Meaning | Trade-off |
|-----------|---------|-----------|
| **At-most-once** | No duplicates, but may lose messages | Fast (fire and forget) |
| **At-least-once** | No loss, but may duplicate | Requires idempotent consumers |
| **Exactly-once** | No loss, no duplicates | Complex; Kafka transactions or SQS deduplication |

**Idempotency pattern (SQS/Kafka at-least-once):**
```java
public void processOrderPayment(OrderEvent event) {
    // Guard: check if already processed
    if (processedEventRepository.existsById(event.getEventId())) {
        log.info("Duplicate event {}, skipping", event.getEventId());
        return;
    }
    // Idempotency key in database
    processPayment(event);
    processedEventRepository.save(new ProcessedEvent(event.getEventId(), Instant.now()));
}
```

### RabbitMQ Exchange Types

```
Direct Exchange:  route by exact routing key
  Producer → [exchange] → routing_key="order.created" → queue "order-processing"

Topic Exchange:   route by pattern
  "order.#" matches "order.created", "order.fulfilled", "order.cancelled"
  "*.created" matches "order.created", "product.created"

Fanout Exchange:  broadcast to all bound queues (ignore routing key)

Headers Exchange: route by message headers (rarely used)
```

---

## 3. Available as a Service

| Service | Type | Notes |
|---------|------|-------|
| **Amazon SQS** | Queue | Managed, serverless, at-least-once; FIFO queues for ordering |
| **Amazon SNS** | Pub/Sub | Fan-out to SQS, Lambda, HTTP, email, SMS |
| **Amazon MSK** | Kafka | Managed Apache Kafka on AWS |
| **Amazon EventBridge** | Event Bus | Schema registry, event routing by pattern, SaaS integrations |
| **RabbitMQ** | Queue + Exchange | OSS; powerful routing; requires ops; managed via Amazon MQ |
| **Apache Kafka** | Stream | OSS; durable, replayed; Confluent Cloud is managed version |
| **Google Pub/Sub** | Queue + Stream | Managed; at-least-once; push + pull; 7-day retention |
| **Azure Service Bus** | Queue + Topic | Managed; AMQP; dead letter support; sessions for ordering |
| **Azure Event Hub** | Stream | Kafka-compatible; partitioned; consumer groups |
| **NATS / JetStream** | Queue + Stream | OSS; extremely fast; NATS JetStream adds persistence |
| **Pulsar** | Queue + Stream | OSS; geo-replication; tiered storage; competing with Kafka |

---

## 4. How to Build From Scratch

### Spring Boot + SQS Consumer

```java
@Component
public class OrderEventConsumer {

    private final SqsAsyncClient sqsClient;
    private final String queueUrl;

    @SqsListener("order-processing-queue")
    public void processOrderEvent(OrderEvent event, @Header("MessageId") String messageId) {
        log.info("Processing order event: {}", event.getOrderId());
        try {
            orderService.processPayment(event);
        } catch (TransientException e) {
            // Re-throw to prevent ACK → message redelivered after visibility timeout
            throw e;
        } catch (PermanentException e) {
            // Catch + log but don't re-throw → ACK happens → message deleted
            // Message will go to DLQ after maxReceiveCount
            log.error("Permanent failure for order {}, discarding", event.getOrderId(), e);
        }
    }
}
```

### Spring Boot + Kafka Consumer

```java
@Service
public class OrderKafkaConsumer {

    @KafkaListener(
        topics = "order-events",
        groupId = "order-processing-service",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<String, OrderEvent> record) {
        log.info("Partition: {}, Offset: {}, Key: {}", 
            record.partition(), record.offset(), record.key());
        
        OrderEvent event = record.value();
        orderService.process(event);
        // Offset committed automatically (enable.auto.commit=true → at-most-once)
        // Or manually: acknowledgment.acknowledge() → at-least-once
    }
}

// For manual offset commit (at-least-once):
@KafkaListener(topics = "order-events", groupId = "payment-service")
public void consume(OrderEvent event, Acknowledgment ack) {
    try {
        paymentService.charge(event);
        ack.acknowledge();  // Commit offset only after successful processing
    } catch (Exception e) {
        // Don't ack → message redelivered
        log.error("Failed to process, will retry", e);
    }
}
```

### Dead Letter Queue Pattern

```java
// SQS DLQ: After maxReceiveCount (e.g., 5) failed attempts, route to DLQ
// Configure in SQS: RedrivePolicy { maxReceiveCount: 5, deadLetterTargetArn: <DLQ ARN> }

// DLQ processor (manual inspection + retry or alert)
@SqsListener("order-processing-dlq")
public void processDLQ(OrderEvent event, @Header("ApproximateReceiveCount") int receiveCount) {
    log.error("DLQ message after {} attempts: orderId={}", receiveCount, event.getOrderId());
    alertingService.sendAlert("Order processing failed: " + event.getOrderId());
    // Optionally: enriched logging to Datadog, PagerDuty alert
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **Message ordering with multiple consumers** | SQS standard queue: no ordering across consumers | Use SQS FIFO queue (ordered per MessageGroupId); Kafka: single consumer per partition for strict ordering; partition by order ID for per-customer ordering |
| **Consumer falls behind (lag)** | Slow consumer, traffic spike → queue depth grows indefinitely | Monitor queue depth (CloudWatch metric); auto-scale consumer fleet on queue depth; set alert at depth > N |
| **Message poison (repeated failures)** | Malformed message causes consumer to crash repeatedly | DLQ after N retries; validate schema at consumer startup; schema registry prevents bad messages at source |
| **Duplicate processing** | Re-delivery due to network failure between processing and ACK | Idempotency key in DB; check-and-set pattern; use exactly-once Kafka transactions for critical paths |
| **Fan-out amplification** | One SNS event → 100 SQS queues → 100 consumers simultaneously spiky | Rate limit downstream consumers; each SQS queue has its own processing rate; add exponential backoff |
| **Large messages** | SQS limit 256KB; Kafka default 1MB | Store payload in S3, send only reference in message (the "claim check" pattern): `{ "payloadKey": "s3://bucket/payload-uuid" }` |
| **Hot partition Kafka** | All messages route to one partition (bad key, or null key) | Distribute partition key carefully; `orderId % numPartitions` for routing; random key for pure parallel processing |

---

## 6. Interview Tradeoff Q&A

**Q: When would you use a message queue vs a stream?**
> Use a **message queue** (SQS, RabbitMQ) when: each message should be processed by exactly one consumer (work queue pattern), you don't need to replay, and the queue acts as a buffer for competitive consumption. Use a **stream** (Kafka, Kinesis) when: multiple independent consumer groups need to process the same events (e.g., email AND analytics AND fraud detection all processing the same order event), you need replay capability (audit log, new service catching up), or event ordering within a partition matters. The key distinction: queue = message consumed and deleted; stream = log that persists for replay.

**Q: How do you prevent duplicate processing in an at-least-once delivery system?**
> Make every consumer **idempotent**: before processing, check if the event's unique ID was already processed (check idempotency table in DB). Use a database unique constraint on the event ID as the "immune system" — even if two concurrent consumers try to insert the same ID, only one will succeed. For high-throughput, use Redis SETNX: `SET event:{id} 1 NX EX 86400` returns `true` only if key didn't exist — if `false`, skip. For Kafka exactly-once in critical paths (financial transactions), use Kafka transactions: producer marks offset committed atomically with the downstream write.

**Q: How do you scale a message consumer fleet?**
> Monitor the key metric: **consumer lag** (for Kafka) or **ApproximateNumberOfMessagesVisible** (SQS). Set up auto-scaling: when lag > threshold, scale out consumer instances. For Kafka: each consumer instance in a group owns one or more partitions; max parallelism = number of partitions. If lag grows and you're already at max consumers, add partitions (but this is permanent and requires rebalancing). For SQS: consumer count can exceed message count (idle consumers just poll). Use ECS/K8s with KEDA (Kubernetes Event-Driven Autoscaling) that scales based on queue depth.

**Q: How would you handle a scenario where the downstream service is slow and messages are piling up?**
> This is the **backpressure** problem. Options in order of preference: (1) **Scale out consumers** — add instances; works if the downstream bottleneck is throughput-limited. (2) **Batch processing** — process messages in batches of 10/50/100 instead of one at a time to reduce per-message overhead. (3) **Rate limit consumers** — deliberately slow consumption to protect downstream from thundering herd; better to process at stable 1000/s than burst 10000/s and cause failures. (4) **Circuit breaker** — if downstream is fully down, stop consuming, let queue buffer messages, resume when service recovers. (5) **Increase consumer visibility timeout** (SQS) to avoid premature re-delivery during slow processing.

---

## 7. When NOT to Use

- **For request-response RPC calls**: if you need a synchronous response (HTTP 200 with result body), messaging adds unnecessary complexity. gRPC or REST is appropriate.
- **For very low-latency communication (<10ms)**: messaging adds overhead (enqueue + dequeue round trip). Direct in-process calls, gRPC, or shared cache are faster.
- **For extremely small scale (single-instance apps)**: an in-process queue (Java `LinkedBlockingQueue`, Spring `@Async`) is sufficient. Kafka/SQS adds operational overhead only justified at scale.
- **When strict ordering across all partitions is needed**: Kafka guarantees ordering within a partition, not globally. If you need total ordering, you need a single partition (no horizontal scaling) or a different design.
