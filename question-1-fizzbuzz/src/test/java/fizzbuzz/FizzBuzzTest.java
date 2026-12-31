package fizzbuzz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Equivalence classes of a number in the sequence:
//   A. not divisible by 3 or 5 -> the number
//   B. divisible by 3 only     -> Fizz
//   C. divisible by 5 only     -> Buzz
//   D. divisible by 3 and 5    -> FizzBuzz
// Equivalence classes of n: valid (1-100), below 1, above 100.
class FizzBuzzTest {

    // Edge case: lower bound. A single item, so no comma.
    @Test
    void lowerBoundReturnsSingleNumberWithoutComma() {
        assertEquals("1", FizzBuzz.upTo(1));
    }

    // Specific requirement: comma separator, no spaces, no trailing comma.
    @Test
    void numbersAreSeparatedByCommaOnly() {
        assertEquals("1,2", FizzBuzz.upTo(2));
    }

    // Class B: first multiple of 3.
    @Test
    void multipleOfThreeIsFizz() {
        assertEquals("1,2,Fizz", FizzBuzz.upTo(3));
    }

    // Class C: first multiple of 5.
    @Test
    void multipleOfFiveIsBuzz() {
        assertEquals("1,2,Fizz,4,Buzz", FizzBuzz.upTo(5));
    }

    // More members of B and C (6, 9, 10): rules out comparing to 3 and 5 only.
    @Test
    void laterMultiplesAreAlsoReplaced() {
        assertEquals("1,2,Fizz,4,Buzz,Fizz,7,8,Fizz,Buzz", FizzBuzz.upTo(10));
    }

    // Class D: first multiple of both, and the example from the requirements.
    @Test
    void multipleOfThreeAndFiveIsFizzBuzz() {
        assertEquals("1,2,Fizz,4,Buzz,Fizz,7,8,Fizz,Buzz,11,Fizz,13,14,FizzBuzz",
                FizzBuzz.upTo(15));
    }

    // Second member of D: rules out treating 15 as a special case.
    @Test
    void laterCommonMultipleIsAlsoFizzBuzz() {
        assertEquals("1,2,Fizz,4,Buzz,Fizz,7,8,Fizz,Buzz,11,Fizz,13,14,FizzBuzz,"
                        + "16,17,Fizz,19,Buzz,Fizz,22,23,Fizz,Buzz,26,Fizz,28,29,FizzBuzz",
                FizzBuzz.upTo(30));
    }

    // Edge case: just below the upper bound.
    @Test
    void justBelowUpperBound() {
        assertEquals(UP_TO_99, FizzBuzz.upTo(99));
    }

    // Edge case: upper bound is included. Covers every number in the range.
    @Test
    void upperBoundIsIncluded() {
        assertEquals(UP_TO_99 + ",Buzz", FizzBuzz.upTo(100));
    }

    // Invalid input: 0 and 101 are next to the range, -5 is a negative number.
    // The requirements define only the valid range; throwing is our decision.
    @ParameterizedTest
    @ValueSource(ints = {-5, 0, 101})
    void outOfRangeIsRejected(int n) {
        assertThrows(IllegalArgumentException.class, () -> FizzBuzz.upTo(n));
    }

    private static final String UP_TO_99 =
            "1,2,Fizz,4,Buzz,Fizz,7,8,Fizz,Buzz,11,Fizz,13,14,FizzBuzz,"
            + "16,17,Fizz,19,Buzz,Fizz,22,23,Fizz,Buzz,26,Fizz,28,29,FizzBuzz,"
            + "31,32,Fizz,34,Buzz,Fizz,37,38,Fizz,Buzz,41,Fizz,43,44,FizzBuzz,"
            + "46,47,Fizz,49,Buzz,Fizz,52,53,Fizz,Buzz,56,Fizz,58,59,FizzBuzz,"
            + "61,62,Fizz,64,Buzz,Fizz,67,68,Fizz,Buzz,71,Fizz,73,74,FizzBuzz,"
            + "76,77,Fizz,79,Buzz,Fizz,82,83,Fizz,Buzz,86,Fizz,88,89,FizzBuzz,"
            + "91,92,Fizz,94,Buzz,Fizz,97,98,Fizz";
}
