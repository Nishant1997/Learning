# Problem: Design Notification Delivery System

**Category:** Generic Interview | **Difficulty:** Hard

## Problem Statement
Design a notification system that supports email, SMS, and push with retry, deduplication, and delivery status tracking.

## Constraints
- 50M notifications/day
- At-least-once delivery
- Idempotent consumption required

## Topics It Touches
- Queue-based architecture
- Idempotency keys
- Retry policies and DLQs

## Concepts & Algorithms
- Producer-consumer with message queue
- Exponential backoff
- Dead-letter queue handling
- Outbox pattern for consistency

## Solution Approach
1. API writes notification requests to durable store + outbox
2. Publisher sends to queue
3. Channel workers consume and deliver
4. Failures retried with backoff, poison messages to DLQ
5. Maintain status table for observability

## Complexity Analysis
- Throughput scales horizontally by consumers

## Follow-up Questions
1. Exactly-once vs at-least-once tradeoff?
2. How to support user channel preferences?
