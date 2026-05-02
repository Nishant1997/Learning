# Mock Testing with Mockito — Interview Questions

---

## Level 1: Junior (0–2 years)
*Tests: core Mockito concepts, basic stubbing and verification.*

**Q1. What is the difference between a mock, a stub, and a spy?**
> A stub returns a canned value — you set it up to return what the test needs: `given(repo.findById(1L)).willReturn(Optional.of(user))`. A mock is a stub that also records interactions so you can verify they happened: `verify(emailService).send(...)`. A spy wraps a real object — by default it calls real methods, but you can override specific ones. Spies are riskier because they execute real code; prefer them only when partial mocking of a real object is genuinely necessary.

**Q2. How do you create mocks in JUnit 5 with Mockito?**
> Add `@ExtendWith(MockitoExtension.class)` to the test class, then annotate fields with `@Mock`. Use `@InjectMocks` on the class under test to let Mockito inject the mocks automatically via constructor or field injection. Alternatively, use `Mockito.mock(Type.class)` in the test body.

**Q3. What does `@InjectMocks` do?**
> It creates an instance of the annotated class and injects all `@Mock` and `@Spy` fields in the test class into it (by constructor first, then setter, then field). It removes the need to manually call `new ServiceUnderTest(mockA, mockB)`.

**Q4. What is the difference between `when(...).thenReturn(...)` and `given(...).willReturn(...)`?**
> They are functionally equivalent. `given/willReturn` is the BDDMockito style — it reads like "given that this method returns X, when the test runs...". It aligns better with the Arrange-Act-Assert structure: the arrange reads "given X", the act reads "when I call Y", the assert reads "then Z". Prefer BDDMockito for consistency.

---

## Level 2: Mid-Level (2–5 years)
*Tests: argument matchers, ArgumentCaptor, verify patterns, spy usage.*

**Q1. When would you use `ArgumentCaptor` vs `eq()` in a verify statement?**
> Use `eq(value)` when you want to assert the exact argument value inline as part of the verify. Use `ArgumentCaptor` when you want to make multiple fine-grained assertions about the captured argument, or when the argument is a complex object built internally. `ArgumentCaptor` lets you treat the captured value like a first-class assertion subject.

**Q2. How does `@Spy` differ from `@Mock`?**
> A `@Mock` creates a completely empty double — all methods return default values (null, 0, false) unless stubbed. A `@Spy` wraps a real object — all unstubbbed methods execute real code. Use `@Spy` sparingly: typically to override one method of a real object in an integration scenario, or to verify calls on a real object. `doReturn().when(spy)...` is required (not `when(spy).thenReturn()`) to avoid calling the real method during setup.

**Q3. Why does Mockito 5 use strict stubbing by default?**
> Strict stubbing (the default `STRICT_STUBS` setting) fails a test if a stub is set up but never called, and if an argument doesn't match a stub. This prevents "zombie stubs" — stubs from earlier versions of a test that no longer reflect current behavior but also don't cause failures. Strict stubs force tests to be precise and up to date. When strict stubs cause false positives (e.g., shared `@BeforeEach` stubs), the fix is to move stubs into individual tests, not to disable strictness globally.

**Q4. How do you stub a method to throw an exception?**
> `given(client.fetch(any())).willThrow(new NetworkException("timeout"))`. For void methods: `willThrow(ex).given(service).send(any())`. For Spy: `doThrow(ex).when(spy).method()`.

---

## Level 3: Senior (5–8 years)
*Tests: design implications, mock vs fake decisions, anti-pattern diagnosis.*

**Q1. When should you prefer a fake over a mock?**
> Use a fake when: the interaction has meaningful state (an in-memory repository that tracks what was saved is better than mocking `save()` and `findById()` independently). Use a fake when the mock setup is longer than the test itself — that's a signal the real behavior is complex enough to warrant a lightweight implementation. Use a fake when the same collaborator is used across many tests — maintain one fake instead of stubbing in every test class.

**Q2. What does it signal when a Mockito test requires more than 3 stubs to set up?**
> It usually signals one of: (1) the class under test has too many dependencies — SRP violation; (2) you're testing at the wrong level — should be a higher-level integration test; (3) the test has too wide a scope — should be narrowed. More than 3 stubs for a single behavior test is a design smell, not a testing problem.

**Q3. How do you test behavior that depends on a side effect inside a mocked void method?**
> Capture the argument passed to the void method and assert on the captured value. Or use a callback via `willAnswer(invocation -> { /* inspect args */ return null; })`. Avoid asserting the sequence of calls (call order) — that tests internals, not behavior.

---

## Level 4: Staff / Principal (8+ years)
*Tests: Mockito architecture decisions, when not to use Mockito, team guidance.*

**Q1. How do you decide the boundary between mocking and using real objects?**
> Mock the boundary between your domain and external systems: the database, the network, the file system, time, randomness. Use real objects for all domain and application logic. This keeps your domain model testable with complete confidence and your mocks minimal and stable. The boundary should map to adapter interfaces (ports in hexagonal architecture). Every mock that exists inside the domain boundary signals a leaky abstraction.

**Q2. A team member says "we shouldn't verify in tests, only assert on return values." How do you respond?**
> Partially right. For queries (methods that return a value), asserting on the result is always preferred — it tests observable behavior. For commands (void methods whose purpose IS the side effect), verification is necessary: `verify(emailService).send(...)` is the only way to assert an email was sent. The rule is: prefer state-based assertions (on return values or side effect state) over interaction-based assertions (verify calls). Use verification only when the interaction IS the effect you're testing.
