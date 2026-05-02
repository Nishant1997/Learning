# Basic Agent Loop

## Core Loop

1. Observe state and user goal.
2. Plan next action.
3. Use tool or reason internally.
4. Evaluate result.
5. Repeat until completion or stop condition.

## Failure Modes

1. Tool misuse due to weak contracts.
2. Looping without progress checks.
3. Context drift from poor state summaries.

## Interview Checkpoints

1. How do you detect no-progress loops?
2. Where do you enforce safety checks?
3. Why should tool interfaces be strongly typed?
