package org.sandyrl9372.reports;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Keeps the current Extent test per thread so parallel tests log to the right entry.
 */
public final class ExtentTestManager {

    private static final Logger log = LogManager.getLogger(ExtentTestManager.class);
    private static final ThreadLocal<ExtentTest> TEST = new ThreadLocal<>();

    private ExtentTestManager() {
    }

    /**
     * Creates a test entry in the report for the current thread.
     *
     * @param name        test name shown in the report
     * @param description test description (may be empty)
     * @param categories  categories/tags, e.g. class name and browser
     * @return created test, or null when the report is disabled
     */
    public static ExtentTest createTest(String name, String description, String... categories) {
        ExtentReports extent = ExtentManager.getExtent();
        if (extent == null) {
            return null;
        }
        ExtentTest test;
        synchronized (ExtentTestManager.class) {
            test = extent.createTest(name, description == null ? "" : description);
        }
        for (String category : categories) {
            if (category != null && !category.isBlank()) {
                test.assignCategory(category);
            }
        }
        TEST.set(test);
        log.debug("Extent test created: {}", name);
        return test;
    }

    /** @return Extent test of the current thread, or null */
    public static ExtentTest getTest() {
        return TEST.get();
    }

    /** Removes the current test from the report (used when a test is retried). */
    public static void removeCurrentTest() {
        ExtentTest test = TEST.get();
        ExtentReports extent = ExtentManager.getExtent();
        if (test != null && extent != null) {
            synchronized (ExtentTestManager.class) {
                extent.removeTest(test);
            }
        }
        TEST.remove();
    }

    /** Clears the current thread's test reference. */
    public static void unload() {
        TEST.remove();
    }
}
