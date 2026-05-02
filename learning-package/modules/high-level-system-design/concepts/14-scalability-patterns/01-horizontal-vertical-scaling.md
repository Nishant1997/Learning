# Horizontal vs Vertical Scaling

## What
Horizontal scaling adds more instances. Vertical scaling increases the size of one instance.

## Why
You need predictable growth under load while controlling cost, reliability, and complexity.

## How
- Vertical: upgrade CPU/RAM on one node.
- Horizontal: add N identical nodes behind a load balancer.

```text
Vertical: 1 x large instance
Horizontal: N x small/medium instances + LB
```

## Tradeoffs
- Vertical pros: simple, fewer moving parts, lower latency in some cases.
- Vertical cons: hard limits, single point of failure, expensive high-end hardware.
- Horizontal pros: high availability, rolling deploys, elastic capacity.
- Horizontal cons: distributed complexity, coordination overhead.

## Build From Scratch Checklist
- Add a health endpoint (`/health`) and readiness checks.
- Put service behind L7 load balancer.
- Enable connection draining for safe scale-in.
- Configure autoscaling targets (CPU + request latency + queue depth).
- Add min/max instance guardrails and cooldown periods.

## Managed Services
- AWS: ASG, ECS Service Auto Scaling, EKS HPA
- GCP: MIG, GKE HPA
- Azure: VM Scale Sets, AKS HPA

## Failure Modes
- Cold starts: warm-up or gradual traffic ramp.
- Thrash scaling: add cooldown and multi-metric policies.
- Scale-in data loss: drain traffic before termination.

## Interview Q&A
Q: Why not always scale vertically?
A: It hits hardware ceilings and creates single-node blast radius.

Q: Why not always scale horizontally?
A: Stateful systems and distributed coordination can make it costly and complex.