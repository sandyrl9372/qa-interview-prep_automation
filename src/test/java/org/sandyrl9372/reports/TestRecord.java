package org.sandyrl9372.reports;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Result of one test, collected during the run and used to build the PDF report.
 */
public class TestRecord {

    /**
     * One screenshot taken during the test.
     *
     * @param label caption (step name / assertion message)
     * @param event screenshot event, e.g. {@code CHECKPOINT}
     * @param path  absolute file path
     */
    public record Screenshot(String label, String event, String path) {
    }

    private final String name;
    private final String className;
    private final String browser;
    private final long startMillis;
    private volatile String status = "RUNNING";
    private volatile long durationMs;
    private volatile int retryCount;
    private volatile String errorMessage;
    private volatile String stackTrace;
    private final List<Screenshot> screenshots = new CopyOnWriteArrayList<>();

    /**
     * Creates a record when a test starts.
     *
     * @param name      test name (with data label)
     * @param className simple class name
     * @param browser   browser used
     */
    public TestRecord(String name, String className, String browser) {
        this.name = name;
        this.className = className;
        this.browser = browser;
        this.startMillis = System.currentTimeMillis();
    }

    /** @return test name */
    public String getName() {
        return name;
    }

    /** @return simple class name */
    public String getClassName() {
        return className;
    }

    /** @return browser used */
    public String getBrowser() {
        return browser;
    }

    /** @return start time in epoch millis */
    public long getStartMillis() {
        return startMillis;
    }

    /** @return PASS, FAIL or SKIP */
    public String getStatus() {
        return status;
    }

    /** @param status PASS, FAIL or SKIP */
    public void setStatus(String status) {
        this.status = status;
    }

    /** @return duration in milliseconds */
    public long getDurationMs() {
        return durationMs;
    }

    /** @param durationMs duration in milliseconds */
    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    /** @return how many times the test was retried */
    public int getRetryCount() {
        return retryCount;
    }

    /** @param retryCount how many times the test was retried */
    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    /** @return failure message, or null */
    public String getErrorMessage() {
        return errorMessage;
    }

    /** @param errorMessage failure message */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /** @return short stack trace, or null */
    public String getStackTrace() {
        return stackTrace;
    }

    /** @param stackTrace short stack trace */
    public void setStackTrace(String stackTrace) {
        this.stackTrace = stackTrace;
    }

    /** @return screenshots taken during the test */
    public List<Screenshot> getScreenshots() {
        return screenshots;
    }

    /**
     * Adds a screenshot to this test.
     *
     * @param screenshot screenshot details
     */
    public void addScreenshot(Screenshot screenshot) {
        screenshots.add(screenshot);
    }
}
