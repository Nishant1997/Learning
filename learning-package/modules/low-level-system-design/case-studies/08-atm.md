# ATM LLD

Focus:
- Authentication and session lifecycle
- Cash dispensing and denomination strategy
- Transaction logging and rollback handling

Key objects:
- ATM, CardReader, Session, AccountService, CashDispenser, TransactionLog

Core tradeoff:
- Strong consistency and auditability vs lower latency and simpler flow.