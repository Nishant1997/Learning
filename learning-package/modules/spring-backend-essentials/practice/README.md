# Spring Backend Essentials Practice

## Purpose
Practice production-oriented backend reasoning for JSON, API contracts, and library selection.

## Folders
- `problem-kits/`: per-problem workflow folders
- `solutions/`: reference solutions and tradeoff notes

Inside `solutions/`, use `coding-references/` for Java/Spring skeletons.

## Suggested Cadence
1. Solve one JSON/API contract scenario
2. Solve one architecture/library choice scenario
3. Write a short decision note: what library, why, and failure modes

## How to Check if Your Answer is Correct
1. Use `problem-kits/00-self-grading-template.md` for scoring.
2. Compare your answer against `problem-kits/<problem-name>/04-answer-key.md` when available.
3. If score < 70, revise and re-submit once.
4. If score 70 to 84, harden rollout and observability sections.
5. Target 85+ for production-ready quality.

## How to Add Coding Proof
1. Start from `solutions/coding-references/` nearest topic file.
2. Adapt skeleton to your own domain names and flow.
3. Add one negative-path test for each scenario.

## Recommended Solve Flow
1. Open `problem-kits/<problem-name>/01-problem-statement.md`
2. Answer `problem-kits/<problem-name>/02-developer-questions.md`
3. Write implementation notes in `problem-kits/<problem-name>/03-solution.md`
4. Validate with `problem-kits/<problem-name>/04-answer-key.md` when available.

## Practice Deliverables (Important)
For each problem submission include:
1. Problem restatement and assumptions
2. Library/API choices and why
3. Core methods/annotations used
4. Tradeoffs (performance, reliability, complexity)
5. Failure-mode handling and fallback behavior
6. Validation/test strategy

## Review Rubric
- Correctness of contract and compatibility strategy
- Appropriate library selection
- Method-level understanding (not just naming a library)
- Operational readiness (metrics, tracing, logging)
