# Movie Ticket Booking LLD

Focus:
- Show seat locking and expiration
- Booking confirmation and payment flow
- Concurrent booking conflict handling

Key objects:
- Show, Seat, SeatLock, Booking, Payment, BookingService

Core tradeoff:
- Optimistic seat lock with retries vs pessimistic lock with lower contention risk.