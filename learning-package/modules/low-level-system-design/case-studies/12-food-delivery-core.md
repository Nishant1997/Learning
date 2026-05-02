# Food Delivery Core LLD

Focus:
- Cart to order conversion
- Order state transitions
- Payment and inventory coordination

Key objects:
- Cart, Order, OrderItem, PaymentService, InventoryService, OrderWorkflow

Core tradeoff:
- Strong synchronous orchestration vs eventually-consistent event-driven flow.