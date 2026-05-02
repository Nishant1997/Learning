# Interview Engineering Playbook — Training

---

## Why This Exists

Technical interviews test problem-solving process as much as final solutions. An engineer who explains their reasoning clearly, adjusts after a hint, and self-corrects communicates readiness for collaborative engineering. This section teaches structured interview execution.

---

## The 6-Step Problem-Solving Framework

```
1. CLARIFY     — understand the problem (inputs, outputs, constraints)
2. BASELINE    — state the brute-force approach and complexity
3. OPTIMIZE    — derive a better solution with reasoning
4. CODE        — write clean, testable Java
5. TEST        — trace through examples and edge cases
6. REFLECT     — state tradeoffs and alternatives
```

---

## Step 1: Clarify Before Writing a Single Line

Never start coding immediately. Clarifying saves you from solving the wrong problem.

**Questions to ask:**
- "What are the input types and ranges?"
- "Can inputs be null or empty?"
- "Is there a memory or time constraint I should target?"
- "Are there duplicates? Is the sort order guaranteed?"
- "Should I handle invalid input, or assume it's always valid?"

**Example clarification (Two Sum):**
```
Interviewer: "Find two numbers in an array that add to a target."

You: "A few clarifications — can I assume there's always exactly one solution?
     Are there negative numbers? Can I use extra space, or must I do it in-place?
     Is the array sorted?"
```

Asking these questions signals senior-level thinking. Juniors often skip straight to coding.

---

## Step 2: State the Brute-Force First

Stating the naive O(n²) solution demonstrates that you understand the problem and are methodically building toward optimization.

```java
// Two Sum — Brute Force
// Time: O(n²), Space: O(1)
public int[] twoSumBruteForce(int[] nums, int target) {
    for (int i = 0; i < nums.length - 1; i++) {
        for (int j = i + 1; j < nums.length; j++) {
            if (nums[i] + nums[j] == target) {
                return new int[]{i, j};
            }
        }
    }
    throw new IllegalArgumentException("No solution found");
}
```

Say: "Brute force is O(n²) time and O(1) space. We check every pair. Let me see if we can do better."

---

## Step 3: Derive the Optimized Approach — Think Out Loud

Don't just jump to the optimal solution. Articulate the insight that leads you there.

```java
// Key insight: for each nums[i], we know exactly what we need: (target - nums[i])
// If we've seen that value earlier, we found our pair.
// Store what we've seen in a HashMap: value → index

// Two Sum — Optimized
// Time: O(n), Space: O(n)
public int[] twoSum(int[] nums, int target) {
    Map<Integer, Integer> seen = new HashMap<>();

    for (int i = 0; i < nums.length; i++) {
        int complement = target - nums[i];

        if (seen.containsKey(complement)) {
            return new int[]{seen.get(complement), i};
        }

        seen.put(nums[i], i);
    }

    throw new IllegalArgumentException("No solution found");
}
```

Say: "The HashMap lets us check 'have I seen the complement?' in O(1), turning O(n²) into O(n). Trade: O(n) extra space."

---

## Step 4: Write Production-Quality Code

**Coding standards during interviews:**

1. **Name by intent, not by abbreviation**
   ```java
   // Bad: i, j, cmp, sz, lst
   // Good: index, complement, currentSize, listeners
   ```

2. **Handle edge cases at the top**
   ```java
   public int[] twoSum(int[] nums, int target) {
       if (nums == null || nums.length < 2) {
           throw new IllegalArgumentException("Array must have at least 2 elements");
       }
       // ... rest
   }
   ```

3. **Keep methods focused** — one method does one thing
4. **Use early returns** to reduce nesting
5. **Don't over-engineer** — no abstractions for problems that don't require them

---

## Step 5: Test With Examples

Walk through your code manually with:
- A normal example
- Edge case: empty input
- Edge case: single element
- Edge case: duplicates
- Edge case: negative values (if applicable)

```
Dry run: nums=[2,7,11,15], target=9
i=0: complement=7, seen={}, NOT found. seen={2:0}
i=1: complement=2, seen={2:0}, FOUND! return [0,1]  ✓

Edge: nums=[3,3], target=6
i=0: complement=3, seen={}, NOT found. seen={3:0}
i=1: complement=3, seen={3:0}, FOUND! return [0,1]  ✓
```

---

## Step 6: Reflect on Tradeoffs

End with: "My solution is O(n) time and O(n) space. If memory were constrained, I could sort first and use two pointers: O(n log n) time, O(1) space — but that changes the original indices, which may not be acceptable if we need to return the original positions."

Stating alternatives shows mature engineering judgment.

---

## Complexity Communication Template

When talking about complexity:

```
"The time complexity is O(n log n) because we sort the input,
 and then do O(n) linear scan — the sort dominates.

 Space complexity is O(1) extra (ignoring input storage), because
 I only use constant auxiliary variables.

 The optimal lower bound for comparison-based sorting is O(n log n),
 so this is asymptotically optimal for that step."
```

---

## Edge Case Checklist (Universal)

Run through these mentally for every problem:
1. Empty input (array, string, collection)
2. Single element
3. All elements the same
4. Already sorted (if sorting matters)
5. Large input — does your solution stay within time/space?
6. Null inputs (if the contract doesn't guarantee non-null)
7. Integer overflow (when summing ints, consider `long`)

---

## Behavioral Signals Interviewers Score

| Signal | What They Watch For |
|--------|---------------------|
| Structured thinking | Clear progression from clarify → baseline → optimize → code → test |
| Adaptability | Accepts hints gracefully, adjusts direction without frustration |
| Tradeoff clarity | "This is O(n) time but O(n) space; the alternative is..." |
| Debugging discipline | Traces incorrectly and self-corrects during dry run |
| Communication precision | Speaks in exact terms; doesn't say "it's fast" but "it's O(n)" |

---

## Weekly Practice Plan

| Day | Activity |
|-----|----------|
| Mon-Wed | 3 medium problems |
| Thu | 1 hard problem (timed, 45 min) |
| Fri | Rewrite 1 previous solution from memory |
| Sat | 1 timed mock session with verbal walkthrough |
| Sun | Retrospective: what patterns felt unfamiliar? |
