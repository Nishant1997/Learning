# Model Answers - LLD interview strategy

## Purpose
Use this file to self-evaluate your interview communication, pacing, and design defense quality.

## Training Model Answers

### Level 1 Foundation
- Open with clarifying questions and explicit assumptions.
- Scope MVP first, then mention deferred capabilities.
- Keep the explanation structured and time-aware.

### Level 2 Extensibility
- Show extension hooks without overengineering baseline design.
- Handle requirement changes by isolating impacted components.
- Communicate tradeoffs rather than chasing perfect design.

### Level 3 Correctness
- Call out edge cases, retries, and failure modes clearly.
- Keep invariants and ownership explicit.
- Explain testing and validation approach briefly but concretely.

### Level 4 Quality
- Use concise diagrams and API/contracts to anchor explanation.
- Maintain narrative coherence while handling interruptions.
- Prioritize signal: correctness, reliability, maintainability.

### Level 5 Interview Simulation
- Deliver complete round in 45 to 60 minutes.
- Present one alternative and why you rejected it.
- Close with risks, metrics, and phased rollout idea.

## Production Model Answers

### Concept-Specific Expectations
- P1: recover quickly when scope drifts mid-round.
- P2: keep answers consistent across follow-up questions.
- P3: avoid contradictory retry/error statements under pressure.
- P4: provide partial-solution recovery path if time runs short.
- P5: include security and access-control checkpoints in narrative.
- P6: adapt design to changing constraints without breaking baseline.
- P7: show observability and operability thinking in explanations.
- P8: perform post-round retrospective and improvement loop.

## Self-Check Rubric (1 to 5)
- Structure and pacing
- Technical correctness
- Tradeoff articulation
- Adaptability
- Communication clarity
