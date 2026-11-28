package org.sandyrl9372.reports;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Thread-safe store of all test results of the run, used by the PDF report.
 */
public final class ReportDataStore {

    private static final Logger log = LogManager.getLogger(ReportDataStore.class);
    private static final ConcurrentLinkedQueue<TestRecord> RECORDS = new ConcurrentLinkedQueue<>();
    private static final ThreadLocal<TestRecord> CURRENT = new ThreadLocal<>();
    private static volatile long executionStart = System.currentTimeMillis();
    private static volatile long executionEnd;

    private ReportDataStore() {
    }

    /**
     * Starts a record for the test running on this thread.
     *
     * @param name      test name
     * @param className simple class name
     * @param browser   browser used
     * @return new record
     */
    public static TestRecord start(String name, String className, String browser) {
        TestRecord record = new TestRecord(name, className, browser);
        RECORDS.add(record);
        CURRENT.set(record);
        return record;
    }

    /** @return record of the test running on this thread, or null */
    public static TestRecord current() {
        return CURRENT.get();
    }

    /**
     * Removes a record (used when a test is retried, so only the final attempt is shown).
     *
     * @param record record to remove
     */
    public static void remove(TestRecord record) {
        if (record != null) {
            RECORDS.remove(record);
            log.debug("Removed retried attempt of {}", record.getName());
        }
    }

    /** Clears the current thread's record reference. */
    public static void unload() {
        CURRENT.remove();
    }

    /** @return copy of all records in start order */
    public static List<TestRecord> all() {
        List<TestRecord> list = new ArrayList<>(RECORDS);
        list.sort((a, b) -> Long.compare(a.getStartMillis(), b.getStartMillis()));
        return list;
    }

    /** Marks the start of the execution. */
    public static void markStart() {
        executionStart = System.currentTimeMillis();
    }

    /** Marks the end of the execution. */
    public static void markEnd() {
        executionEnd = System.currentTimeMillis();
    }

    /** @return execution start in epoch millis */
    public static long getExecutionStart() {
        return executionStart;
    }

    /** @return execution end in epoch millis (now, if not ended yet) */
    public static long getExecutionEnd() {
        return executionEnd == 0 ? System.currentTimeMillis() : executionEnd;
    }
}
