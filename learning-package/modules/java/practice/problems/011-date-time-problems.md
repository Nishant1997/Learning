# Date, Time, and Temporal Reasoning Practice Problems

## Problem 1: Timezone Conversion and Display

**Statement:**
You have a REST API that returns events scheduled at specific times. Your service stores all times in UTC (Instant). Clients are in different timezones.

Event: `createdAt: 2024-01-15T10:30:00Z` (UTC)

Request comes from client in New York timezone (EST, UTC-5).

Return the same event, but formatted for the New York client.

**Interview Focus:**
1. Convert UTC to user's timezone.
2. Format for clarity.
3. Handle daylight saving time correctly.

**Solution Outline:**
```java
public EventResponse getEvent(Long eventId, HttpServletRequest req) {
    Event event = repository.findById(eventId);
    
    // Get user's timezone (from preferences, headers, or defaults)
    String tzString = getUserTimezone(req);  // "America/New_York"
    ZoneId userZone = ZoneId.of(tzString);
    
    // Convert UTC Instant to user's local time
    ZonedDateTime userTime = event.createdAt.atZone(userZone);
    // 2024-01-15T10:30:00Z → 2024-01-15T05:30:00-05:00
    
    return EventResponse.builder()
        .createdAt(userTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        .createdAtReadable(userTime.format(
            DateTimeFormatter.ofPattern("MMMM dd, yyyy h:mm a zzz")
        ))
        .build();
}

// Output for New York client:
// createdAt: "2024-01-15T05:30:00-05:00"
// createdAtReadable: "January 15, 2024 5:30 AM EST"
```

---

## Problem 2: Handling DST Transition

**Statement:**
On March 12, 2024 at 2:00 AM EST, clocks spring forward to 3:00 AM EDT. Your service schedules a task to run at 2:30 AM (ambiguous!).

How do you handle this edge case? What does your data model need to store?

**Interview Focus:**
1. Understand DST ambiguity.
2. Make explicit choice of which time you mean.
3. Preserve intent in storage.

**Solution Outline:**
```java
// Problem: 2:30 AM on March 12 doesn't exist (or exists twice depending on definition)
LocalDateTime ambiguous = LocalDateTime.of(2024, 3, 12, 2, 30);

try {
    ZoneId ny = ZoneId.of("America/New_York");
    ZonedDateTime zdt = ambiguous.atZone(ny);  // throws ZoneTransitionException
} catch (ZoneTransitionException e) {
    // Time is ambiguous; must choose BEFORE or AFTER transition
    
    // Option 1: User meant 2:30 AM EST (before spring forward)
    ZonedDateTime beforeDST = ambiguous.atZone(ZoneId.of("America/New_York"))
        .withEarlierOffsetAtOverlap();
    // 2024-03-12T02:30:00-05:00 (EST)
    
    // Option 2: User meant 2:30 AM EDT (after spring forward, but this doesn't exist)
    ZonedDateTime afterDST = ambiguous.atZone(ZoneId.of("America/New_York"))
        .withLaterOffsetAtOverlap();
    // Also 2024-03-12T02:30:00-05:00 in this case
}

// Data model should store:
@Entity
public class ScheduledTask {
    @Column
    private Instant scheduledAt;  // store as UTC, unambiguous
    
    @Column
    private String userProvidedTime;  // e.g., "2024-03-12T02:30:00" (user's local, ambiguous)
    
    @Column
    private String timezone;  // "America/New_York"
    
    @Column
    private String dstHandling;  // "use_earlier_offset" or "use_later_offset"
}

// When converting back to user display:
ZonedDateTime display = scheduledAt.atZone(ZoneId.of(timezone));
```

---

## Problem 3: Business Hours Logic Across Timezones

**Statement:**
A support ticket system should assign tickets to agents based on business hours.

Business hours: 9:00 AM - 5:00 PM Monday-Friday
Support centers in: New York, London, Tokyo

When a ticket is created at 4:00 PM London time on Friday, should it be:
- Assigned to London agent (within business hours)?
- Queued for Monday Tokyo agent (after hours London, early Monday Tokyo)?

Implement assignment logic.

**Interview Focus:**
1. Business hours awareness across timezones.
2. Decision logic: immediate vs queued.
3. Code structure.

**Solution Outline:**
```java
public class SupportTicketAssignmentService {
    private Map<String, BusinessHours> centerHours = Map.ofEntries(
        Map.entry("ny", new BusinessHours("America/New_York")),
        Map.entry("london", new BusinessHours("Europe/London")),
        Map.entry("tokyo", new BusinessHours("Asia/Tokyo"))
    );
    
    public Agent assignTicket(SupportTicket ticket) {
        ZonedDateTime now = ZonedDateTime.now();
        
        // Find all centers currently in business hours
        List<String> availableCenters = centerHours.entrySet().stream()
            .filter(e -> e.getValue().isOpen(now))
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
        
        if (!availableCenters.isEmpty()) {
            // Assign to first available center
            Agent agent = findAgent(availableCenters.get(0));
            return agent;
        } else {
            // All centers closed; queue for next available
            Duration timeToNextOpen = findTimeToNextOpen();
            ticket.setScheduledFor(now.plus(timeToNextOpen));
            ticket.setStatus(TicketStatus.QUEUED);
            return null;  // will be assigned later
        }
    }
    
    private Duration findTimeToNextOpen() {
        ZonedDateTime now = ZonedDateTime.now();
        return centerHours.values().stream()
            .map(h -> h.timeToNextOpen(now))
            .min(Comparator.naturalOrder())
            .orElse(Duration.ofHours(24));  // fallback
    }
}

class BusinessHours {
    private LocalTime openTime = LocalTime.of(9, 0);
    private LocalTime closeTime = LocalTime.of(17, 0);
    private Set<DayOfWeek> closedDays = Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
    private ZoneId timezone;
    
    public boolean isOpen(ZonedDateTime when) {
        ZonedDateTime local = when.withZoneSameInstant(timezone);
        DayOfWeek day = local.getDayOfWeek();
        LocalTime time = local.toLocalTime();
        
        return !closedDays.contains(day) && 
               time.isAfter(openTime) && 
               time.isBefore(closeTime);
    }
    
    public Duration timeToNextOpen(ZonedDateTime from) {
        ZonedDateTime local = from.withZoneSameInstant(timezone);
        
        if (isOpen(local)) {
            return Duration.ZERO;
        }
        
        // Find next open time
        LocalDateTime next = local.toLocalDateTime();
        while (true) {
            next = next.plusDays(1);
            if (!closedDays.contains(next.getDayOfWeek())) {
                next = next.withHour(9).withMinute(0).withSecond(0);
                break;
            }
        }
        
        ZonedDateTime nextOpen = ZonedDateTime.of(next, timezone);
        return Duration.between(local, nextOpen);
    }
}
```

---

## Problem 4: Age Calculation Across Timezones

**Statement:**
A service needs to calculate user age for eligibility checks (e.g., must be 18+). Users are in different timezones.

User's birthdate: 2006-01-15 (stored as LocalDate, no timezone)
Current time: 2024-01-14T23:00:00Z (UTC)

User is in:
1. New York (UTC-5): 2024-01-14 18:00:00 EST → age 17 (hasn't reached 18th birthday yet)
2. Tokyo (UTC+9): 2024-01-15 08:00:00 JST → age 18 (already past 18th birthday)

How do you calculate user age correctly?

**Interview Focus:**
1. Understand age calculation requires timezone awareness.
2. Show how to calculate correctly.
3. Explain security implications.

**Solution Outline:**
```java
public int calculateAge(LocalDate birthDate, ZoneId userTimezone) {
    // Get current date in user's timezone
    LocalDate todayInUserTz = LocalDate.now(userTimezone);
    
    // Calculate age
    int age = Period.between(birthDate, todayInUserTz).getYears();
    
    return age;
}

// Usage:
LocalDate birthDate = LocalDate.of(2006, 1, 15);

ZoneId ny = ZoneId.of("America/New_York");
int ageInNY = calculateAge(birthDate, ny);  // 17

ZoneId tokyo = ZoneId.of("Asia/Tokyo");
int ageInTokyo = calculateAge(birthDate, tokyo);  // 18

// Security consideration:
// Always calculate in user's declared timezone (from profile or IP).
// Don't allow client to choose timezone (abuse potential).
```

---

## Problem 5: Recurring Event Scheduling

**Statement:**
A background job needs to run at "2:00 AM every day" in the user's timezone.

Problem: timezones change (DST transitions), and UTC does not have a fixed 2:00 AM.

How do you store this schedule and execute it correctly?

**Interview Focus:**
1. Separate "user intent" from "execution time."
2. Recalculate next execution periodically.
3. Handle DST transitions gracefully.

**Solution Outline:**
```java
@Entity
public class ScheduledJob {
    @Id
    private Long id;
    
    // What the user asked for
    @Column
    private String timezone;  // "America/New_York"
    
    @Column
    private LocalTime dailyTime;  // 2:00 AM (user's timezone)
    
    // Current scheduled UTC time (recalculated daily)
    @Column
    private Instant nextExecution;
    
    public static ScheduledJob create(String timezone, LocalTime dailyTime) {
        ScheduledJob job = new ScheduledJob();
        job.timezone = timezone;
        job.dailyTime = dailyTime;
        job.recalculateNextExecution();
        return job;
    }
    
    public void recalculateNextExecution() {
        ZoneId zone = ZoneId.of(timezone);
        
        // Start with today at requested time in user's timezone
        LocalDateTime candidate = LocalDateTime.of(LocalDate.now(zone), dailyTime);
        ZonedDateTime candidateZoned = candidate.atZone(zone);
        
        // If already passed today, use tomorrow
        if (candidateZoned.toInstant().isBefore(Instant.now())) {
            candidateZoned = candidateZoned.plusDays(1);
        }
        
        this.nextExecution = candidateZoned.toInstant();
    }
    
    @Scheduled(fixedRate = 1000)  // check every second
    public void checkAndExecute() {
        if (Instant.now().isAfter(nextExecution)) {
            execute();
            recalculateNextExecution();  // schedule next occurrence
        }
    }
    
    private void execute() {
        // Do work
    }
}
```
