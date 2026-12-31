package fizzbuzz;

import java.util.StringJoiner;

public class FizzBuzz {

    private static final int MIN = 1;
    private static final int MAX = 100;

    public static String upTo(int n) {
        if (n < MIN || n > MAX) {
            throw new IllegalArgumentException("n must be between " + MIN + " and " + MAX + ", got " + n);
        }
        StringJoiner announcements = new StringJoiner(",");
        for (int i = 1; i <= n; i++) {
            announcements.add(announce(i));
        }
        return announcements.toString();
    }

    private static String announce(int number) {
        if (number % 15 == 0) {
            return "FizzBuzz";
        }
        if (number % 3 == 0) {
            return "Fizz";
        }
        if (number % 5 == 0) {
            return "Buzz";
        }
        return String.valueOf(number);
    }
}
