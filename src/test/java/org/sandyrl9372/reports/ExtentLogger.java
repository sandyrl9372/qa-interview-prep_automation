package org.sandyrl9372.reports;

import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.markuputils.ExtentColor;
import com.aventstack.extentreports.markuputils.MarkupHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Writes steps to the current Extent test; does nothing when the report is disabled.
 */
public final class ExtentLogger {

    private static final Logger log = LogManager.getLogger(ExtentLogger.class);

    private ExtentLogger() {
    }

    /** @param message step that passed */
    public static void pass(String message) {
        write(Status.PASS, message);
    }

    /** @param message step that failed */
    public static void fail(String message) {
        write(Status.FAIL, message);
    }

    /** @param message informational step */
    public static void info(String message) {
        write(Status.INFO, message);
    }

    /** @param message warning step */
    public static void warning(String message) {
        write(Status.WARNING, message);
    }

    /** @param message skip reason */
    public static void skip(String message) {
        write(Status.SKIP, message);
    }

    /**
     * Logs a coloured label (used for test start/end banners).
     *
     * @param status report status
     * @param text   label text
     * @param color  label colour
     */
    public static void label(Status status, String text, ExtentColor color) {
        ExtentTest test = ExtentTestManager.getTest();
        if (test != null) {
            test.log(status, MarkupHelper.createLabel(text, color));
        }
    }

    /**
     * Logs an exception with its stack trace.
     *
     * @param throwable exception to show
     */
    public static void exception(Throwable throwable) {
        ExtentTest test = ExtentTestManager.getTest();
        if (test != null && throwable != null) {
            test.fail(throwable);
        }
    }

    /**
     * Attaches a screenshot file to the current test.
     *
     * @param status       step status
     * @param label        caption shown above the screenshot
     * @param relativePath screenshot path relative to the report folder
     */
    public static void screenshot(Status status, String label, String relativePath) {
        ExtentTest test = ExtentTestManager.getTest();
        if (test == null) {
            return;
        }
        try {
            test.log(status, label, MediaEntityBuilder.createScreenCaptureFromPath(relativePath, label).build());
        } catch (Exception e) {
            log.warn("Could not attach screenshot to report: {}", e.getMessage());
        }
    }

    // writes one plain step
    private static void write(Status status, String message) {
        ExtentTest test = ExtentTestManager.getTest();
        if (test != null) {
            test.log(status, message);
        }
    }
}
