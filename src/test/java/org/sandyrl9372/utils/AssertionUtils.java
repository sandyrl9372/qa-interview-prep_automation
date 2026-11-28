package org.sandyrl9372.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.enums.ScreenshotEvent;
import org.sandyrl9372.reports.ExtentLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hard and soft assertions that log to Log4j and Extent and take screenshots per {@code screenshot.on}.
 * Soft assertions are checked automatically after each test by the TestListener.
 */
public final class AssertionUtils {

    private static final Logger log = LogManager.getLogger(AssertionUtils.class);
    private static final ThreadLocal<List<String>> SOFT_FAILURES = ThreadLocal.withInitial(ArrayList::new);

    private AssertionUtils() {
    }

    // ---------- Hard assertions ----------

    /**
     * Fails the test immediately when actual does not equal expected.
     *
     * @param actual   actual value
     * @param expected expected value
     * @param message  what is being checked
     * @throws AssertionError if the values differ
     */
    public static void assertEquals(Object actual, Object expected, String message) {
        verify(Objects.equals(actual, expected), message, expectedVsActual(expected, actual), false);
    }

    /**
     * Fails the test immediately when the condition is false.
     *
     * @param condition condition to check
     * @param message   what is being checked
     * @throws AssertionError if the condition is false
     */
    public static void assertTrue(boolean condition, String message) {
        verify(condition, message, "expected [true] but found [false]", false);
    }

    /**
     * Fails the test immediately when the condition is true.
     *
     * @param condition condition to check
     * @param message   what is being checked
     * @throws AssertionError if the condition is true
     */
    public static void assertFalse(boolean condition, String message) {
        verify(!condition, message, "expected [false] but found [true]", false);
    }

    /**
     * Fails the test immediately when the value is null.
     *
     * @param value   value to check
     * @param message what is being checked
     * @throws AssertionError if the value is null
     */
    public static void assertNotNull(Object value, String message) {
        verify(value != null, message, "expected a value but found [null]", false);
    }

    /**
     * Fails the test immediately when the text does not contain the expected part.
     *
     * @param actual   full text
     * @param expected part that must be present
     * @param message  what is being checked
     * @throws AssertionError if the text does not contain the part
     */
    public static void assertContains(String actual, String expected, String message) {
        verify(actual != null && expected != null && actual.contains(expected), message,
                "expected [" + actual + "] to contain [" + expected + "]", false);
    }

    /**
     * Fails the test immediately with a message.
     *
     * @param message failure reason
     * @throws AssertionError always
     */
    public static void fail(String message) {
        verify(false, message, "explicit failure", false);
    }

    // ---------- Soft assertions ----------

    /**
     * Records a failure (test continues) when actual does not equal expected.
     *
     * @param actual   actual value
     * @param expected expected value
     * @param message  what is being checked
     */
    public static void softAssertEquals(Object actual, Object expected, String message) {
        verify(Objects.equals(actual, expected), message, expectedVsActual(expected, actual), true);
    }

    /**
     * Records a failure (test continues) when the condition is false.
     *
     * @param condition condition to check
     * @param message   what is being checked
     */
    public static void softAssertTrue(boolean condition, String message) {
        verify(condition, message, "expected [true] but found [false]", true);
    }

    /**
     * Records a failure (test continues) when the condition is true.
     *
     * @param condition condition to check
     * @param message   what is being checked
     */
    public static void softAssertFalse(boolean condition, String message) {
        verify(!condition, message, "expected [false] but found [true]", true);
    }

    /**
     * Records a failure (test continues) when the text does not contain the expected part.
     *
     * @param actual   full text
     * @param expected part that must be present
     * @param message  what is being checked
     */
    public static void softAssertContains(String actual, String expected, String message) {
        verify(actual != null && expected != null && actual.contains(expected), message,
                "expected [" + actual + "] to contain [" + expected + "]", true);
    }

    /**
     * Fails the test if any soft assertion failed, then clears them. Called automatically after each test.
     *
     * @throws AssertionError listing every soft failure
     */
    public static void assertAll() {
        List<String> failures = new ArrayList<>(SOFT_FAILURES.get());
        SOFT_FAILURES.remove();
        if (!failures.isEmpty()) {
            String summary = failures.size() + " soft assertion(s) failed:\n - " + String.join("\n - ", failures);
            log.error(summary);
            throw new AssertionError(summary);
        }
    }

    /** @return true when the current test has soft assertion failures */
    public static boolean hasSoftFailures() {
        return !SOFT_FAILURES.get().isEmpty();
    }

    /** Clears soft failures of the current thread (called before each test). */
    public static void clearSoftAssertions() {
        SOFT_FAILURES.remove();
    }

    // single place that logs, reports, screenshots and fails
    private static void verify(boolean passed, String message, String detail, boolean soft) {
        String type = soft ? "Soft assert" : "Assert";
        if (passed) {
            log.info("{} passed: {}", type, message);
            ExtentLogger.pass(type + " passed: " + message);
            ScreenshotUtils.capture(ScreenshotEvent.ASSERT_PASS, "Passed: " + message);
            return;
        }
        String failure = message + " -> " + detail;
        log.error("{} failed: {}", type, failure);
        ExtentLogger.fail(type + " failed: " + failure);
        if (soft) {
            SOFT_FAILURES.get().add(failure);
            ScreenshotUtils.capture(ScreenshotEvent.SOFT_FAIL, "Soft assert failed: " + message);
        } else {
            throw new AssertionError(failure);
        }
    }

    // standard expected/actual text
    private static String expectedVsActual(Object expected, Object actual) {
        return "expected [" + expected + "] but found [" + actual + "]";
    }
}
