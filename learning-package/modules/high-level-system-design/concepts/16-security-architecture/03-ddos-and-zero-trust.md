# DDoS Defense and Zero-Trust Architecture

## What
DDoS defense protects availability under malicious traffic. Zero trust enforces continuous identity-based access checks.

## Why
Perimeter-only trust fails once attackers gain internal foothold. Availability attacks can cripple services without robust edge controls.

## How
### DDoS layering
- L3/L4 protection: edge scrubbing and anycast absorption.
- L7 protection: WAF, behavioral bot controls, challenge flows.
- App layer: per-IP/per-user rate limits + queue backpressure.

### Zero-trust principles
- Verify explicitly on every request.
- Least privilege by default.
- Assume breach and limit lateral movement.

### Implementation examples
- mTLS between services (mesh).
- Identity-aware policies (SPIFFE/SPIRE, OPA).
- Segmented network policies in Kubernetes.

## Build From Scratch
- Put API behind CDN/WAF.
- Add token bucket limits in gateway.
- Enforce internal mTLS and service identity checks.
- Add anomaly detection dashboards for traffic spikes.

## Failure Modes
- Overblocking legitimate traffic (false positives).
- East-west trust gaps inside cluster.
- Missing runbooks for attack response escalation.

## Interview Q&A
Q: What does zero trust change compared to perimeter security?
A: It removes implicit trust from network location and requires identity + policy checks on every hop.