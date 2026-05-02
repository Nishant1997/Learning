# Date, Time, and Temporal Reasoning — Training

---

## Why Time Bugs Are Expensive

Date/time failures silently corrupt business behavior: reminders fire at wrong times, billing windows shift, fraud checks run late, and global users see inconsistent schedules. Time is not just a `long` value. It has calendar systems, time zones, daylight-saving transitions, leap years, and business semantics.

---

## Mental Model: Three Different Kinds of Time

1. **Instant (absolute time)**
   - A precise point on global UTC timeline.
   - Example: `2026-04-10T13:20:00Z`

2. **Local date/time (human calendar time)**
   - A wall-clock representation with no timezone attached.
   - Example: `2026-04-10 09:20`

3. **Zoned date/time (local + zone rules)**
   - Local date/time interpreted inside a time zone with DST rules.
   - Example: `2026-04-10T09:20-04:00[America/New_York]`

Confusing these causes most production time bugs.

---

## The Right Java API: java.time (Java 8+)

### Instant

Use `Instant` for storage, cross-service events, and ordering.

```java
Instant createdAt = Instant.now();
Instant expiresAt = createdAt.plus(Duration.ofMinutes(15));

if (Instant.now().isAfter(expiresAt)) {
    // token expired
}
```

---

### LocalDate, LocalTime, LocalDateTime

Use for business concepts that do not inherently require timezone conversion.

```java
LocalDate invoiceDate = LocalDate.of(2026, 4, 10);
LocalTime marketOpen = LocalTime.of(9, 30);
LocalDateTime deadline = LocalDateTime.of(2026, 4, 10, 17, 0);
```

**Important:** `LocalDateTime` is not globally comparable without a zone.

---

### ZonedDateTime

Use for user-facing scheduling and timezone-aware computation.

```java
ZoneId ny = ZoneId.of("America/New_York");
ZoneId london = ZoneId.of("Europe/London");

ZonedDateTime nyTime = ZonedDateTime.now(ny);
ZonedDateTime londonTime = nyTime.withZoneSameInstant(london); // same instant, different local time
```

---

### Duration vs Period

- `Duration`: machine time (seconds/nanos)
- `Period`: calendar time (years/months/days)

```java
Duration latency = Duration.ofMillis(250);
Period billingCycle = Period.ofMonths(1);

LocalDate start = LocalDate.of(2026, 1, 31);
System.out.println(start.plus(Period.ofMonths(1))); // 2026-02-28
```

Calendar semantics matter; month arithmetic is not fixed hours.

---

## Why Old APIs Are Error-Prone

`java.util.Date` and `Calendar` are legacy APIs with pitfalls:
- mutability
- implicit timezone assumptions
- awkward month/day indexing rules
- poor readability and thread-safety concerns

Prefer `java.time` types everywhere in modern Java.

---

## Conversion Patterns

### Persist as UTC Instant, display in user zone

```java
// Stored in DB
Instant createdAt = Instant.parse("2026-04-10T13:20:00Z");

// Display for user
ZoneId userZone = ZoneId.of("Asia/Kolkata");
String display = DateTimeFormatter.ISO_ZONED_DATE_TIME
    .format(createdAt.atZone(userZone));
```

### Convert LocalDateTime + Zone to Instant

```java
LocalDateTime meetingLocal = LocalDateTime.of(2026, 4, 10, 9, 0);
ZoneId zone = ZoneId.of("America/Los_Angeles");
Instant meetingInstant = meetingLocal.atZone(zone).toInstant();
```

---

## DST (Daylight Saving Time): Core Concepts

Two DST edge cases:

1. **Gap** (spring forward): certain local times do not exist
2. **Overlap** (fall back): certain local times occur twice

```java
ZoneId zone = ZoneId.of("America/New_York");
LocalDateTime local = LocalDateTime.of(2026, 3, 8, 2, 30); // may be in DST gap

ZonedDateTime zdt = local.atZone(zone); // Java resolves based on zone rules
```

Always test scheduling logic around transition dates.

---

## Business Time Patterns

### Business-hours check

```java
public boolean isWithinBusinessHours(ZonedDateTime t) {
    DayOfWeek day = t.getDayOfWeek();
    LocalTime time = t.toLocalTime();

    boolean weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    if (weekend) return false;

    return !time.isBefore(LocalTime.of(9, 0)) && time.isBefore(LocalTime.of(17, 0));
}
```

### Next business day

```java
public LocalDate nextBusinessDay(LocalDate d) {
    LocalDate cur = d.plusDays(1);
    while (cur.getDayOfWeek() == DayOfWeek.SATURDAY || cur.getDayOfWeek() == DayOfWeek.SUNDAY) {
        cur = cur.plusDays(1);
    }
    return cur;
}
```

---

## Formatting and Parsing

Use explicit formatters. Avoid ad-hoc string parsing.

```java
DateTimeFormatter inputFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
LocalDateTime parsed = LocalDateTime.parse("2026-04-10 18:45:00", inputFmt);

DateTimeFormatter outputFmt = DateTimeFormatter.ofPattern("dd MMM uuuu HH:mm z");
String out = parsed.atZone(ZoneId.of("Europe/Berlin")).format(outputFmt);
```

---

## Rules of Thumb

1. Persist timestamps as `Instant` (UTC)
2. Convert to user zone only at presentation boundaries
3. Use `ZonedDateTime` when business logic depends on local zone rules
4. Never use server default timezone implicitly in domain logic
5. Use `Clock` injection for testable time-dependent code

```java
public class TokenService {
    private final Clock clock;

    public TokenService(Clock clock) {
        this.clock = clock;
    }

    public boolean isExpired(Instant expiry) {
        return Instant.now(clock).isAfter(expiry);
    }
}
```

---

## Learn More
- [Java Time Package Javadoc](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/time/package-summary.html)
- [DateTimeFormatter Javadoc](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/time/format/DateTimeFormatter.html)
- [IANA Time Zone Database](https://www.iana.org/time-zones)
- [Baeldung — Java Date Time API](https://www.baeldung.com/java-8-date-time-intro)
