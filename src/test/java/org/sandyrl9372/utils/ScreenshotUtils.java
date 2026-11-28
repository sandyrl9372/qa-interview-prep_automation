package org.sandyrl9372.utils;

import com.aventstack.extentreports.Status;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.driver.DriverManager;
import org.sandyrl9372.enums.ScreenshotEvent;
import org.sandyrl9372.exceptions.FrameworkException;
import org.sandyrl9372.reports.ExtentLogger;
import org.sandyrl9372.reports.ExtentManager;
import org.sandyrl9372.reports.ReportDataStore;
import org.sandyrl9372.reports.TestRecord;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Takes file and Base64 screenshots and attaches them to the report based on {@code screenshot.on}.
 */
public final class ScreenshotUtils {

    private static final Logger log = LogManager.getLogger(ScreenshotUtils.class);
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("HHmmss_SSS");

    private ScreenshotUtils() {
    }

    /**
     * Takes a screenshot at a named step when {@code CHECKPOINT} is enabled; otherwise does nothing.
     * <p>Example: {@code ScreenshotUtils.checkpoint("Results page shown");}</p>
     *
     * @param stepName label shown in the report
     */
    public static void checkpoint(String stepName) {
        capture(ScreenshotEvent.CHECKPOINT, stepName);
    }

    /**
     * @param event screenshot event
     * @return true when the event is enabled in {@code screenshot.on}
     */
    public static boolean isEnabled(ScreenshotEvent event) {
        return ConfigManager.getInstance().getScreenshotEvents().contains(event);
    }

    /**
     * Takes, saves and attaches a screenshot if the event is enabled. Never throws.
     *
     * @param event event that triggered the screenshot
     * @param label caption (step name / assertion message)
     * @return saved file path, or null when skipped or failed
     */
    public static Path capture(ScreenshotEvent event, String label) {
        if (!isEnabled(event) || !DriverManager.hasDriver()) {
            return null;
        }
        try {
            String fileName = sanitize(currentTestName()) + "_" + event + "_" + LocalDateTime.now().format(FILE_TS) + ".png";
            Path target = ExtentManager.getScreenshotDir().resolve(fileName);
            File source = ((TakesScreenshot) DriverManager.getDriver()).getScreenshotAs(OutputType.FILE);
            FileUtils.copyFile(source, target.toFile());
            log.debug("Screenshot [{}] saved: {}", event, target);

            ExtentLogger.screenshot(statusFor(event), label, FrameworkConstants.SCREENSHOT_FOLDER + "/" + fileName);
            TestRecord record = ReportDataStore.current();
            if (record != null) {
                record.addScreenshot(new TestRecord.Screenshot(label, event.name(), target.toString()));
            }
            return target;
        } catch (Exception e) {
            log.warn("Screenshot [{}] failed: {}", event, e.getMessage());
            return null;
        }
    }

    /**
     * Saves a screenshot to the given file, regardless of {@code screenshot.on}.
     *
     * @param filePath target file path
     * @return saved file
     * @throws FrameworkException if the screenshot cannot be saved
     */
    public static File takeScreenshot(String filePath) {
        try {
            File source = ((TakesScreenshot) DriverManager.getDriver()).getScreenshotAs(OutputType.FILE);
            File target = new File(filePath);
            FileUtils.copyFile(source, target);
            log.debug("Screenshot saved: {}", target.getAbsolutePath());
            return target;
        } catch (IOException e) {
            log.error("Unable to save screenshot to {}", filePath, e);
            throw new FrameworkException("Unable to save screenshot to " + filePath, e);
        }
    }

    /**
     * Returns the current page as a Base64 PNG string.
     *
     * @return Base64 screenshot
     * @throws FrameworkException if no browser is running
     */
    public static String getBase64() {
        return ((TakesScreenshot) DriverManager.getDriver()).getScreenshotAs(OutputType.BASE64);
    }

    // report status that matches the event
    private static Status statusFor(ScreenshotEvent event) {
        return switch (event) {
            case HARD_FAIL, SOFT_FAIL -> Status.FAIL;
            case ASSERT_PASS, TEST_PASS_END -> Status.PASS;
            default -> Status.INFO;
        };
    }

    // running test name from the log context
    private static String currentTestName() {
        String name = ThreadContext.get(FrameworkConstants.LOG_TEST_NAME_KEY);
        return name == null || name.isBlank() ? "test" : name;
    }

    // makes a string safe for a file name
    private static String sanitize(String value) {
        String clean = value.replaceAll("[^a-zA-Z0-9_-]+", "_");
        return clean.length() > 80 ? clean.substring(0, 80) : clean;
    }
}
