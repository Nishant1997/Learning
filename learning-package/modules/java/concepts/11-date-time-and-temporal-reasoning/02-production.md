# Date, Time, and Temporal Reasoning — Production Use Cases and Debugging

---

## Incident 1: Users in Tokyo Got Alerts 9 Hours Late

**Symptom:** A global reminder service worked in US testing but reminders for APAC customers arrived hours late.

**Root cause:** Timestamps stored and interpreted as server-local `LocalDateTime` (UTC server), then displayed without zone conversion.

```java
// BUG: local server time treated as universal truth
LocalDateTime scheduledAt = LocalDateTime.parse(request.getScheduledTime());
if (LocalDateTime.now().isAfter(scheduledAt)) {
    sendReminder();
}
```

`LocalDateTime` has no timezone. Comparing it across users in different zones is incorrect.

### Fix

Store and compare in `Instant`.

```java
ZoneId userZone = ZoneId.of(request.getUserTimezone());
LocalDateTime userLocal = LocalDateTime.parse(request.getScheduledTime());
Instant scheduledInstant = userLocal.atZone(userZone).toInstant();

if (Instant.now().isAfter(scheduledInstant)) {
    sendReminder();
}
```

Persist `scheduledInstant` to DB. Convert back to user zone only for display.

---

## Incident 2: Billing Job Ran Twice on DST Fall-Back Day

**Symptom:** Monthly billing in New York ran twice at 1:30 AM on DST overlap day, charging some users twice.

**Root cause:** Scheduler keyed by local wall-clock hour/minute without deduplication by absolute instant.

### Fix strategy

1. Represent schedule trigger as `Instant`
2. Maintain idempotency key per billing cycle
3. If local-time scheduler is required, resolve overlap deterministically and dedupe by business key

```java
String idempotencyKey = accountId + ":" + billingCycleMonth;
if (alreadyProcessed(idempotencyKey)) {
    return;
}
processBilling(accountId);
markProcessed(idempotencyKey);
```

For time-triggered jobs: always combine scheduling logic with idempotency.

---

## Incident 3: SLA Window Miscalculated by 1 Day

**Symptom:** Support escalation SLA said "resolve within 2 business days." Tickets opened Friday were escalated Monday incorrectly.

**Root cause:** Added 48 hours using `Duration.ofHours(48)` instead of business-day logic.

### Incorrect

```java
Instant deadline = openedAt.plus(Duration.ofHours(48));
```

This includes weekends, which violated business policy.

### Correct

Use business-calendar semantics.

```java
public LocalDate addBusinessDays(LocalDate start, int days) {
    LocalDate cur = start;
    int added = 0;
    while (added < days) {
        cur = cur.plusDays(1);
        DayOfWeek d = cur.getDayOfWeek();
        if (d != DayOfWeek.SATURDAY && d != DayOfWeek.SUNDAY) {
            added++;
        }
    }
    return cur;
}
```

Then compose with zone and local business close time.

---

## Production Patterns That Work

### Pattern 1: UTC at Rest, Zone at Edges

- DB: `Instant` / epoch millis (UTC)
- APIs: include explicit timezone fields if receiving local human input
- UI: render in user-selected zone

```java
record Meeting(Instant startsAtUtc, Instant endsAtUtc) {}
```

### Pattern 2: Clock Injection for Deterministic Tests

```java
class RenewalService {
    private final Clock clock;

    RenewalService(Clock clock) { this.clock = clock; }

    boolean shouldRenew(Instant expiry) {
        return !Instant.now(clock).isBefore(expiry);
    }
}

// test
Clock fixed = Clock.fixed(Instant.parse("2026-04-10T12:00:00Z"), ZoneOffset.UTC);
```

No flaky tests tied to wall-clock time.

### Pattern 3: Explicit Timezone in APIs

```json
{
  "scheduledDate": "2026-04-10",
  "scheduledTime": "09:00",
  "timezone": "America/New_York"
}
```

If timezone is missing, server must reject request with validation error.

---

## Debugging Time Bugs: Practical Workflow

### 1. Capture all temporal dimensions in logs

For any time-sensitive operation, log:
- Input local date/time
- Input timezone
- Converted UTC instant
- Server timezone
- Current instant at evaluation

```java
log.info("schedule_evaluation",
    "inputLocal", inputLocal,
    "inputZone", zone,
    "convertedInstant", converted,
    "nowInstant", Instant.now(),
    "serverZone", ZoneId.systemDefault());
```

### 2. Reproduce using fixed clock and known DST dates

Create deterministic tests around DST boundaries:
- Spring forward day
- Fall back day
- Leap day (Feb 29)

### 3. Check serialization/deserialization contracts

Verify every service uses ISO-8601 with timezone or UTC `Z` suffix.

Bad payload example:
```json
{ "timestamp": "2026-04-10 09:00:00" }
```

Good payload example:
```json
{ "timestamp": "2026-04-10T09:00:00-04:00" }
```

---

## Common Production Anti-Patterns

1. Using `LocalDateTime.now()` in backend logic without zone context
2. Parsing custom date strings without explicit formatter
3. Assuming server timezone equals user timezone
4. Scheduling recurring jobs by adding fixed duration instead of calendar semantics
5. Missing idempotency on time-triggered tasks

---

## Migration Pattern from Legacy Date API

```java
// Legacy
Date legacy = new Date();

// Modern
Instant instant = legacy.toInstant();
ZonedDateTime userView = instant.atZone(ZoneId.of("Europe/Paris"));
```

For new code, avoid introducing `Date`/`Calendar`.

---

## Learn More
- [Date Time API Guide — Oracle](https://docs.oracle.com/javase/tutorial/datetime/)
- [DST and Time Zones — IANA](https://www.iana.org/time-zones)
- [Baeldung — Java Daylight Saving](https://www.baeldung.com/java-daylight-savings)
- [Google SRE Book — Time and State Sections](https://sre.google/sre-book/table-of-contents/)
