# Alerting and Dashboards

## What
Alerting detects user-impacting issues quickly. Dashboards provide fast diagnosis context.

## Why
Without signal quality, teams either miss outages or drown in false alarms.

## How
### Alerting hierarchy
- Page: user-impacting SLI breach (error rate, latency, availability).
- Ticket: infrastructure drift and capacity warnings.
- Info: non-actionable trends.

### SLO burn-rate model
- Fast burn: high urgency, short windows.
- Slow burn: lower urgency, long windows.
- Use multi-window conditions to reduce noise.

## Dashboard design
- Row 1: RED metrics (rate, errors, duration).
- Row 2: saturation (threads, DB pool, queue depth).
- Row 3: downstream dependency health.
- Row 4: business KPIs.
- Include runbook links and owner contacts.

## Build From Scratch
- Prometheus recording rules for SLIs.
- Alertmanager routes by severity/team.
- Grafana dashboards templated per service.
- On-call escalation policy in PagerDuty/Opsgenie.

## Failure Modes
- Alert fatigue from non-actionable alerts.
- Missing ownership metadata.
- Dashboards with no common time range or trace links.

## Interview Q&A
Q: What makes an alert good?
A: It is actionable, tied to user impact, and routed to the right owner with a runbook link.