# Elevator System LLD

Focus:
- Scheduling strategy (SCAN, nearest-car)
- Request queues and state transitions
- Door and safety rules

Key objects:
- ElevatorController, ElevatorCar, Request, Scheduler, FloorPanel

Core tradeoff:
- Throughput optimization vs fairness/wait-time guarantees.