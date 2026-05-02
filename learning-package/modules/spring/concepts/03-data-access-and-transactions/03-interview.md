# Data Access and Transactions - Interview

## Questions You Should Answer Clearly
1. Where should transaction boundaries live and why?
2. How do you prevent double-write behavior under retries?
3. What isolation level would you pick for high-contention payment flows?
4. When do you choose JPA vs SQL-first approaches?

## Strong Answer Signals
1. Explains consistency and latency tradeoffs.
2. Discusses idempotency and rollback behavior.
3. Includes monitoring and runbook-oriented thinking.

## Coding Examples You Can Explain

```java
@Service
class TransferService {
	private final AccountRepository accountRepository;

	TransferService(AccountRepository accountRepository) {
		this.accountRepository = accountRepository;
	}

	@Transactional(isolation = Isolation.REPEATABLE_READ)
	public void transfer(String from, String to, BigDecimal amount) {
		Account source = accountRepository.findByIdForUpdate(from)
				.orElseThrow();
		Account target = accountRepository.findByIdForUpdate(to)
				.orElseThrow();
		source.debit(amount);
		target.credit(amount);
	}
}
```

```java
public interface AccountRepository extends JpaRepository<Account, String> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Account a where a.id = :id")
	Optional<Account> findByIdForUpdate(@Param("id") String id);
}
```

Confidence Boost: You can confidently answer transaction-boundary and isolation questions when you can show row-lock based critical-section code.

## Try It Yourself (10-15 min)
1. Prepare a crisp answer: where transaction boundaries should live and why.
2. Compare REPEATABLE_READ and READ_COMMITTED for one payment scenario.
3. Walk through one idempotency design that prevents duplicate writes.
