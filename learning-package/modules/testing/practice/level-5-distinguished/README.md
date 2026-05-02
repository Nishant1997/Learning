# Level 5 — Distinguished: Testing Philosophy and Platform Strategy

## Focus

Define first-principles testing strategy. Make and defend tradeoff decisions. Design platform-wide testing infrastructure. Establish mutation testing as a quality gate. Influence organizational testing culture.

---

## Problems

1. A team proposes: "We will write only E2E tests — they prove the system works end-to-end and we don't need lower tests." Write a principled refutation covering: feedback speed, failure localization, flakiness, infrastructure cost, and what is irreplaceable about each lower pyramid level.

2. Your platform has 15 services. You observe: total CI pipeline time is 45 minutes, mutation score average is 35%, flaky test rate is 12% of runs. Design a 3-quarter improvement roadmap with measurable targets: what you will do, in what order, why, and how success is measured.

3. Design a testing strategy for a polyglot platform (Java backend, TypeScript frontend, Python ML service, Go gateway). Which testing principles are language-agnostic? Which tools do you use per language? How does the contract layer (Pact) span all four?

4. You propose introducing Pitest with `mutationThreshold=80` as a CI gate. Three senior engineers push back: "Pitest is slow and will break builds for trivial getter mutations." Formulate a principled response that addresses: performance (incremental vs full), trivial mutant exclusion (which packages to exclude), and rollout strategy (threshold ramp-up).

5. Write the `02-writing-standards.md` section "Testing Philosophy and Principles" that will govern test quality across a 50-person engineering organization. It should cover: what makes a test valuable, when to mock vs use real, the coverage metric trap, contract testing mandate, and the E2E count rule. Make it concise enough to be referenced in code review.

---

## Completion Criteria

- E2E-only refutation uses concrete cost/benefit numbers (time, MTTR, confidence scope).
- 3-quarter roadmap has specific, measurable targets (e.g., "flaky rate < 2%", "CI time < 15 minutes").
- Polyglot strategy names specific tools for each language AND a shared Pact Broker.
- Pitest pushback response includes specific Maven configuration (exclude patterns, incremental mode).
- Writing standards document is self-contained, actionable, and < 2 pages.
