# Library Management LLD

Focus:
- Catalog search and inventory tracking
- Borrow/return/reservation workflow
- Fine policy and notifications

Key objects:
- Book, BookCopy, Member, Loan, Reservation, FinePolicy

Core tradeoff:
- Rich domain model with strict invariants vs simpler CRUD model.