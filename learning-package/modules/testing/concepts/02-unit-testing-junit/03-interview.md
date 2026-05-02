# Unit Testing with JUnit 5 — Interview Questions

---

## Level 1: Junior (0–2 years)
*Tests: JUnit 5 basics, AAA discipline, assertion fundamentals.*

**Q1. What is the Arrange-Act-Assert pattern?**
> Arrange-Act-Assert (AAA) is a structure for unit tests. Arrange: set up inputs, dependencies, and initial state. Act: execute exactly one behavior. Assert: verify the outcome. The pattern makes tests readable as specifications. Separating the three sections with blank lines makes structure visible without comments.

**Q2. Why should a test have only one Act step?**
> One Act step makes the test's purpose unambiguous. Two Act steps usually mean two distinct behaviors are being tested, which should be two separate tests. If one fails, you immediately know which behavior broke. Two act steps also hide whether the second act depends on the first, making debugging harder.

**Q3. What annotations do you use to run setup code before each test?**
> `@BeforeEach` runs before every test method. Use it to reset mutable state, re-create objects under test, and prepare fixtures. `@BeforeAll` runs once for the whole class.

**Q4. What is the difference between `assertEquals` (JUnit) and `assertThat` (AssertJ)?**
> `assertEquals(expected, actual)` is the JUnit built-in. `assertThat(actual).isEqualTo(expected)` is AssertJ — the subject always comes first in the fluent chain, which matches how we read it. AssertJ also gives much better failure messages: it shows the actual and expected values with context, while JUnit often shows just "expected: <X> but was: <Y>" with no description.

**Q5. What does `@Disabled` do?**
> `@Disabled("reason")` skips a test. Unlike deleting a test, it preserves the test and documents why it's skipped. Always include a reason — a disabled test with no explanation becomes permanently forgotten technical debt.

---

## Level 2: Mid-Level (2–5 years)
*Tests: parameterized tests, exception testing, lifecycle, best practices.*

**Q1. When would you use `@ParameterizedTest` instead of multiple individual tests?**
> When the same behavior needs to be verified for multiple inputs that differ only in data. For example, price calculation with different tax rates, or input validation with many invalid inputs. `@MethodSource` is best for complex objects, `@CsvSource` for simple pairs, `@ValueSource` for a list of single primitives. Parameterized tests reduce duplication but can hide intent if the test name doesn't describe each scenario — always add `name = "..."` to the annotation.

**Q2. How do you test that a method throws the correct exception?**
> Use AssertJ's `assertThatThrownBy(() -> ...)` — it lets you chain assertions on the exception itself: type, message, cause. Avoid `assertThrows` when you also want to assert the exception message, because it returns the exception and requires a separate assertion.

**Q3. What is `assertSoftly` and when do you use it?**
> `assertSoftly(softly -> { ... })` runs all assertions inside the lambda and collects all failures before reporting, instead of stopping at the first failure. Use it when a single test needs to validate multiple independent fields of one result object — so a failure in field A doesn't hide a failure in field B.

**Q4. Your test class has 20 test methods and each one sets up the same object. How do you handle this?**
> Create the shared object in a `@BeforeEach` method and assign it to a fresh instance field for each test. Avoid `@BeforeAll` for mutable objects because `@BeforeAll` runs once and shares the object across tests, which can cause state leakeage. Prefer immutable shared fixtures in `@BeforeAll` only.

---

## Level 3: Senior (5–8 years)
*Tests: design for testability, brittle test diagnosis, tradeoffs.*

**Q1. How do you make a legacy class testable when it has many static dependencies and `new` inside methods?**
> The key is dependency inversion. Replace `new X()` with constructor-injected `X`. Wrap static calls in a thin adapter interface (`Clock`, `UuidProvider`, `FileSystem`). Once dependencies are injectable, they can be replaced in tests without reflection or PowerMock. This is also a design improvement — static calls are hidden side effects.

**Q2. A test suite has 500 unit tests and takes 4 minutes to run. What would you investigate?**
> First, check if tests marked as "unit" are actually starting a Spring context — `@SpringBootTest` in a unit test class is the most common culprit. Second, check for blocking I/O: thread sleeps, network calls, file system access. Third, check if Testcontainers is starting in unit tests. Unit tests should complete in seconds total; if they don't, some tests are not really isolated.

**Q3. How do you test randomness or non-deterministic behavior?**
> Inject a `java.util.Random`, `UUID` supplier, or `SecureRandom` as a dependency and use a seeded instance in tests for repeatable behavior. If the output is non-deterministic by design (sampling), test the distribution properties (range, bounds, expected frequency over N samples) rather than exact values.

---

## Level 4: Staff / Principal (8+ years)
*Tests: testing architecture decisions, team standards, tooling tradeoffs.*

**Q1. How do you eliminate test duplication across a large module without compromising test clarity?**
> Use `@ParameterizedTest` with `@MethodSource` for data variation. Use builder patterns (`Order.builder().defaults().withStatus(CANCELLED)`) for fixtures. Create factory methods or test object mothers for recurring domain objects. Avoid base test classes that hide setup — prefer explicit `@BeforeEach` in each class even if it's repetitive, because test isolation clarity matters more than DRY at the test level.

**Q2. When would you recommend replacing a mock with a fake?**
> When the mock setup is more complex than the class under test, or when the mock's stubbing encodes business rules that should be in a real object. For example, an in-memory `OrderRepository` that checks uniqueness is better than a mock that returns different things per call. Fakes exercise the interface contract from the consumer's perspective; mocks only check that specific methods were called with specific arguments.
