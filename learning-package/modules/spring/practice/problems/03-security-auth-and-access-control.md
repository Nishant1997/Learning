# Problem Set 03: Security, Auth, and Access Control

## Problem 1: Endpoint Hardening
Sensitive endpoint is accessible with broader role than intended.

Tasks:
1. Define least-privilege access policy.
2. Add method-level authorization checks.
3. Add tests for allow and deny paths.

## Problem 2: Token Validation Gaps
Intermittent auth failures occur during key rotation.

Tasks:
1. Define token validation rules (issuer, audience, clock skew).
2. Define key rotation strategy without downtime.
3. Define observability signals for auth regression.

## Problem 3: PII Exposure in Logs
Error logs include sensitive data fields.

Tasks:
1. Define redaction policy and enforcement points.
2. Add CI check for forbidden logging patterns.
3. Define emergency response if sensitive logs are discovered.
