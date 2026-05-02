# Payment System

## Goal
Process payments safely with high integrity, auditability, and fraud controls.

## Core Design
- Payment intent lifecycle.
- Ledger-style immutable transaction records.
- Idempotency keys for API calls.
- Outbox events for downstream reconciliation.

## Data Model
- Payment intent, authorization, capture, refund, settlement.

## Scaling Notes
- Strong consistency for money movements.
- Multi-step saga with compensations.
- PCI scope reduction via tokenized card handling.