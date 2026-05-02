package learningpackage.java.practice.solutions;

import java.util.HashMap;
import java.util.Map;

/**
 * Efficient solutions for Java interview practice.
 */
public final class TwoSumSolution {

    private TwoSumSolution() {
        // Utility class.
    }

    /**
     * Returns indices of the two elements whose sum equals the target.
     *
     * <p>Approach: one-pass hash map where key is value and value is index.
     * For each number x at index i, check whether target - x was seen earlier.
     * If yes, return the stored index and i.
     *
     * <p>Time complexity: O(n)
     * <br>Space complexity: O(n)
     *
     * @param nums input array
     * @param target target sum
     * @return size-2 array containing pair of indices
     * @throws IllegalArgumentException if no valid pair exists
     */
    public static int[] twoSum(final int[] nums, final int target) {
        final Map<Integer, Integer> seenIndexByValue = new HashMap<>();

        for (int i = 0; i < nums.length; i++) {
            final int value = nums[i];
            final int required = target - value;
            final Integer matchIndex = seenIndexByValue.get(required);

            if (matchIndex != null) {
                return new int[] {matchIndex, i};
            }

            seenIndexByValue.put(value, i);
        }

        throw new IllegalArgumentException("No two-sum pair exists for the provided input.");
    }
}
