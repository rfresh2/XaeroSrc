package xaero.src.util;

public final class Checks {
    private Checks() {}

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
