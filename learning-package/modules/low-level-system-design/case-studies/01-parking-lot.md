# Parking Lot LLD

Focus:
- Spot allocation strategy
- Ticket lifecycle
- Entry/exit flow
- Fee policy abstraction

Key objects:
- ParkingLot, Floor, Spot, Ticket, Gate, FeePolicy, PaymentService

Core tradeoff:
- Fast spot lookup vs strict nearest-spot optimization.