# Date, Time, and Temporal Reasoning — Interview Questions

---

## Level 1: Junior (0–2 years)

---

**Q1: Why should timestamps usually be stored in UTC?**

UTC is timezone-independent and unambiguous. If each server/user stores local time, values become hard to compare across regions and DST transitions.

---

**Q2: What's the difference between LocalDateTime and ZonedDateTime?**

- `LocalDateTime`: date + time, no timezone
- `ZonedDateTime`: date + time + timezone rules

Use `ZonedDateTime` when actual zone behavior matters.

---

**Q3: What type would you use for "user birth date"?**

`LocalDate`, because birth date has no timezone or time-of-day meaning.

---

**Q4: What type would you use for "event happened at this exact moment"?**

`Instant`, because it represents a global point in time.

---

**Q5: Why is java.util.Date considered problematic?**

Legacy API issues: mutability, confusing semantics, and poor timezone ergonomics. Modern Java uses `java.time`.

---

## Level 2: Mid-Level (2–5 years)

---

**Q1: How do you convert a user's local scheduled time to UTC for storage?**

```java
LocalDateTime local = LocalDateTime.parse("2026-04-10T09:00:00");
ZoneId zone = ZoneId.of("America/New_York");
Instant utc = local.atZone(zone).toInstant();
```

Store `utc` in DB.

---

**Q2: What's the difference between Duration and Period?**

- `Duration`: machine time (seconds/nanos), good for timeouts/latency
- `Period`: calendar units (years/months/days), good for business cycles

---

**Q3: Why can adding 24 hours be different from adding 1 day?**

DST transitions can make calendar days 23 or 25 hours. `plus(Duration.ofHours(24))` and `plusDays(1)` are not always equivalent in zoned contexts.

---

**Q4: How do you parse a date-time string safely?**

Use explicit formatter and handle parse exceptions.

```java
DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
LocalDateTime t = LocalDateTime.parse("2026-04-10 18:00:00", fmt);
```

Avoid relying on default locale/timezone parsing.

---

**Q5: What are two DST edge cases you should test?**

1. Spring-forward gap (non-existent local times)
2. Fall-back overlap (same local time occurs twice)

---

## Level 3: Senior (5–8 years)

---

**Q1: A reminder service sends notifications late only for some regions. How do you debug?**

1. Verify input payload includes timezone
2. Log local input time, timezone, converted instant, and now instant
3. Check if conversion uses server default zone accidentally
4. Reproduce with fixed `Clock` and region-specific test cases
5. Audit serialization format between services (must carry offset/zone)

---

**Q2: How would you model a recurring schedule: "every business day at 9 AM in user's zone"?**

Model:
- Store user zone (`ZoneId`)
- Store local schedule (`LocalTime`)
- Compute next run from current local date with business-day calendar
- Convert each occurrence to `Instant` for execution

Avoid fixed UTC intervals for local business schedules.

---

**Q3: What contract would you enforce for time fields in service APIs?**

Preferred contracts:
1. Absolute timestamp fields as ISO-8601 with `Z` or explicit offset
2. Local human scheduling fields must include explicit `timezone`
3. Reject ambiguous timestamp formats

Example valid:
```json
{ "executedAt": "2026-04-10T13:20:00Z" }
```

Example valid local scheduling:
```json
{ "date": "2026-04-10", "time": "09:00", "timezone": "Asia/Tokyo" }
```

---

**Q4: How do you make time-dependent tests deterministic?**

Inject `Clock` into services and use fixed clocks in tests.

```java
Clock fixed = Clock.fixed(Instant.parse("2026-04-10T00:00:00Z"), ZoneOffset.UTC);
Service s = new Service(fixed);
```

Never call `Instant.now()` directly inside domain logic if test determinism matters.

---

**Q5: How do you prevent duplicate execution for jobs scheduled around DST overlap?**

Use idempotency keys at business-operation level (e.g., account + billing cycle). Scheduler may fire twice; operation executes once.

---

## Level 4: Staff / Principal (8+ years)

---

**Q1: Design a global scheduling system supporting 50 time zones and region-specific holidays.**

Key components:
1. Canonical storage in `Instant`
2. User profile contains `ZoneId` and locale preferences
3. Region-specific holiday calendar service
4. Scheduler computes next execution using local business rules then converts to `Instant`
5. Idempotent execution engine with retry safety
6. Audit trail with both local and UTC timestamps

Tradeoff: complexity sits in schedule computation, not execution path.

---

**Q2: How do you perform backward-compatible migration from legacy timestamp formats?**

Plan:
1. Introduce dual-read parser (old + new format)
2. Write in new canonical format only
3. Backfill historical data asynchronously
4. Add metrics: % old-format reads over time
5. Remove old parser once usage reaches near-zero

Guardrail: never break existing clients abruptly.

---

**Q3: What observability fields are mandatory for time-sensitive workflows?**

At minimum:
- `eventTimeUtc`
- `eventTimeLocal`
- `timezone`
- `processingStartUtc`
- `processingEndUtc`
- `clockSkewMs` (if cross-host)
- `requestId` / `traceId`

Without both local and UTC views, timezone bugs are hard to reconstruct.

---

**Q4: How do you reason about clock skew in distributed systems?**

Assume clocks are not perfectly synchronized. Use:
- NTP monitoring and skew alerts
- monotonic clocks for elapsed-duration measurement (`System.nanoTime`)
- causal ordering via IDs or sequence numbers when absolute timestamps are insufficient

Do not infer strict ordering from wall-clock timestamps alone under skew.

---

**Q5: How do you choose between event-time and processing-time semantics?**

- Event-time: based on when event actually occurred (analytics, correctness over latency)
- Processing-time: based on when system received event (simpler, lower overhead)

For user-visible business correctness and reordering tolerance, prefer event-time with watermarking concepts.

---

## Level 5: Distinguished Engineer

---

**Q1: How would you design temporal consistency guarantees for a multi-region financial platform?**

Principles:
1. Canonical transaction timeline in UTC instants
2. Region-local business calendars layered above canonical timeline
3. Explicit cut-off policies: settlement windows defined by zone + holiday calendar
4. Immutable event log with temporal versioning for rule changes
5. Replay capability to recompute outcomes under historical rules

This separates legal/business temporal semantics from storage/runtime mechanics.

---

**Q2: What are the biggest hidden risks in temporal modeling at scale?**

1. Policy drift: business rules around time evolve but historical data lacks versioning context
2. Localization assumptions: teams unintentionally encode region-specific logic globally
3. Human vs machine time confusion: operations modeled in durations when they require calendar semantics
4. Data contract ambiguity: missing timezone in upstream payloads

Mitigation requires governance, contracts, and observability, not just good API choices.

---

**Q3: How do you evaluate temporal correctness as an organizational capability?**

Indicators:
- Existence of standardized time contracts and shared libraries
- DST/holiday regression suites in CI
- Incident history related to temporal bugs and recurrence rates
- Clarity of ownership for calendars/timezone data updates
- Ability to explain and replay historical decisions with exact temporal context

Temporal correctness is a socio-technical property, not only a coding concern.

---

**Q4: How would AI-generated code increase temporal bug risk, and what controls would you add?**

Risk: generated code may default to `LocalDateTime.now()` and omit timezone semantics.

Controls:
1. Static analysis rule forbidding implicit default timezone in domain logic
2. Mandatory API schema checks for timestamp fields
3. Code review checklist item for temporal semantics
4. Golden tests around DST transitions and cross-zone comparisons

AI boosts velocity; guardrails must preserve correctness.

---

**Q5: What future challenges do you foresee for temporal reasoning in globally distributed software?**

- Increasing legal/regulatory temporal constraints by jurisdiction
- More real-time cross-region coordination where skew and latency matter
- Long-lived auditability needs requiring replayable time semantics
- Hybrid human/AI systems needing explainable temporal decisions

The winning organizations will treat time as first-class architecture, not utility code.
