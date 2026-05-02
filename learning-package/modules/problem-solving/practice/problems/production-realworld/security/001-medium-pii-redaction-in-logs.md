# Problem: PII Redaction in Application Logs

**Category:** Security | **Difficulty:** Medium

## Problem Statement
Production logs contain email, phone, and card PAN values, violating compliance requirements.

## Constraints
- 100GB logs/day
- Redaction overhead must be <5%
- Must preserve debugging usefulness

## Topics It Touches
- Secure logging
- Compliance (PCI/GDPR)
- Structured logging pipelines

## Concepts & Algorithms
- Allow-list logging schema
- Regex/token-based masking
- Runtime log filter/interceptor

## Solution Approach
1. Define sensitive field catalog
2. Convert logs to structured JSON
3. Apply redaction filter before sink write
4. Block raw exception dumps with payloads
5. Add CI checks for forbidden patterns

## Follow-up Questions
1. Deterministic tokenization vs masking?
2. How to audit historical log stores?
