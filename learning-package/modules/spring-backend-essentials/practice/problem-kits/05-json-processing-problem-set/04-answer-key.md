# Answer Key: 05 JSON Processing Problem Set

## Problem 1 tolerant parsing
Required:
- Unknown optional fields accepted.
- Required fields still validated.
- Invalid payloads return standardized errors.

## Problem 2 money precision
Required:
- BigDecimal contract.
- Scale and rounding policy.
- Contract tests for serialization and parsing.

## Problem 3 partial update
Required:
- Explicit missing vs null semantics.
- Merge rules that avoid accidental field wipes.
- Entity safety and auditability.

## Problem 4 large payload
Required:
- Streaming or chunking justification.
- Size and timeout guardrails.
- Metrics for payload size and parse latency.
