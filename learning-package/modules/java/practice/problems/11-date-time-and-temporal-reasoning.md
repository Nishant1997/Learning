# Problems: Date-Time and Temporal Reasoning

## Problem 1 (Easy): Daylight Saving Time Edge Case

**Type:** Fundamentals

**Problem Statement:**
You schedule a job to run every day at 2:30 AM local time.

On March 12, 2024 (spring forward in US, 2 AM → 3 AM):

Question: What happens to the 2:30 AM run?

```
Without DST:  2:00 AM → 2:30 AM → 3:00 AM
With DST:     2:00 AM SKIPPED → directly to 3:00 AM
```

**Answer:**
- 2:30 AM doesn't exist that day
- Your scheduler either:
  - Skips the run
  - Runs at 3:30 AM (forward)
  - Runs at 1:30 AM (backward)

Write code to handle this edge case using `java.time.ZonedDateTime`.

---

## Problem 2 (Easy): Timezone Conversion Bug

**Type:** Catch-the-Bug

**Problem Statement:**
User in Tokyo (UTC+9) sees wrong date:

```java
Instant now = Instant.now();  // 2024-01-15T03:00:00Z (UTC)
ZonedDateTime tokyo = now.atZone(ZoneId.of("Asia/Tokyo"));
System.out.println(tokyo.toLocalDate()); // Output?
```

**Output:** 2024-01-15 (Tokyo is UTC+9, so 3 AM UTC = 12 PM Tokyo = same day)

But if display layer uses:
```java
LocalDateTime without timezone = tokyo.toLocalDateTime();
// Displays as "2024-01-15 12:00:00" ✓ Correct
```

But what if code forgets timezone?
```java
Date oldDate = Date.from(Instant.now());  // Legacy code
// No timezone info, interpreted as UTC — wrong in Tokyo!
```

Fix: Use `ZonedDateTime` or `Instant`, never bare `Date`.

---

## Problem 3 (Medium): Temporal Ordering Race

**Type:** Production Issue

**Problem Statement:**
Your distributed system logs events with timestamps:

```
Service A logs: "Event X at 2024-01-15T14:23:45.100Z"
Service B logs: "Event Y at 2024-01-15T14:23:45.099Z"

Replay assumes: X happened before Y
WRONG! B's clock was 1ms behind due to clock skew
```

**Clock Skew Scenario:**
- Server A: NTP time = 14:23:45.100Z
- Server B: NTP time = 14:23:45.099Z (1ms behind, not yet synced)
- A publishes 100, B publishes 99
- Replay assumes 99 < 100, so Y before X
- CAUSALITY VIOLATED

Questions:
1. When is it unsafe to rely on timestamps for ordering?
2. How to detect clock skew?
3. Solution: use vector clocks or logical clocks?

---

## Problem 4 (Medium): Scheduling Across Timezones

**Type:** Production Requirement

**Problem Statement:**
Your company is global. Design a daily standup at 10 AM participant-local time:

Participants:
- San Francisco (UTC-8)
- New York (UTC-5)
- London (UTC+0)
- Tokyo (UTC+9)

All should see "standup at 10 AM your time"

**Wrong approach:**
```java
LocalTime standupTime = LocalTime.of(10, 0);  // 10 AM UTC — wrong for everyone!
```

**Correct approach:**
```java
// For each participant
ZonedDateTime tokyo = LocalTime.of(10, 0)
  .atDate(LocalDate.now())
  .atZone(ZoneId.of("Asia/Tokyo"));  // 10 AM Tokyo time
// Convert to UTC for scheduling
Instant utcTime = tokyo.toInstant();  // 1 AM UTC
```

Design:
1. How to represent "10 AM user local time"?
2. How to schedule meeting at different UTC times?
3. What if meeting crosses DST boundary?

---

## Problem 5 (Hard): Audit Trail and Historical Timezone Rules

**Type:** Production Compliance

**Problem Statement:**
Your system replays events from 2 years ago:

Event log:
```
2022-06-15T14:00:00 America/Los_Angeles (summer, PDT = UTC-7)
2022-06-16T14:00:00 America/Los_Angeles (same time, still PDT)
```

But between 2022 and 2024:
- Arizona (within Arizona zone rules) may have changed DST policy
- A country changed its UTC offset
- Historically, Brazil moved DST dates

**Questions:**
1. When you replay, which timezone rules apply?
2. If Brazil changed offset in 2024, does old event change?
3. How to store immutable historical timezone info?

**Solution:**
```json
{
  "timestamp": "2022-06-15T14:00:00",
  "timezone": "America/Los_Angeles",
  "zoneRules": {
    "version": "2022.01",  // IANA TZDB version
    "isDST": true,
    "offsetSeconds": -25200,  // UTC-7 for that date
    "standardName": "PDT"
  }
}
```

---

## Problem 6 (Hard): Performance Comparison - Temporal Types

**Type:** Performance Optimization

**Problem Statement:**
You have 10 million date conversions per request.

Benchmark:
```
LocalDateTime getDate(long epochMilli) {
  return new Date(epochMilli)
    .toInstant()
    .atZone(ZoneId.systemDefault())
    .toLocalDateTime();  // Expensive!
}

// vs

Instant getTime(long epochMilli) {
  return Instant.ofEpochMilli(epochMilli);  // Direct
}
```

Questions:
1. Why is LocalDateTime conversion expensive?
2. When should you convert vs pass Instant?
3. Benchmark impact at 10M conversions/request

**Expected findings:**
- Multiple allocations (Date → Instant → ZonedDateTime → LocalDateTime)
- TimeZone lookup for each conversion
- Prefer keeping as Instant internally, convert only for display

---

## Solutions Checklist

- [ ] DST edge cases handled (skipped hours, repeated hours)
- [ ] Timezone conversions correct (UTC-based storage)
- [ ] Clock skew acknowledged and mitigated
- [ ] Historical timezone rules preserved
- [ ] Temporal ordering assumptions validated
- [ ] Performance-critical paths use Instant, not LocalDateTime
