package org.sandyrl9372.reports;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.config.EnvDataManager;
import org.sandyrl9372.constants.FrameworkConstants;

import java.nio.file.Path;

/**
 * Creates the per-execution report folder ({@code reports/Report_<timestamp>/}) and the Extent report.
 */
public final class ExtentManager {

    private static final Logger log = LogManager.getLogger(ExtentManager.class);

    private static ExtentReports extent;
    private static String timestamp;
    private static Path reportDir;
    private static boolean initialised;

    private ExtentManager() {
    }

    /**
     * Creates the report folder, removes old folders and starts the Extent report (once per run).
     */
    public static synchronized void init() {
        if (initialised) {
            return;
        }
        ConfigManager config = ConfigManager.getInstance();
        // report folder, timestamp and the folder's log file are created by RunContext when config loads
        timestamp = RunContext.getTimestamp();
        reportDir = RunContext.getReportDir();

        if (config.isReportEnabled()) {
            Path html = reportDir.resolve(FrameworkConstants.EXTENT_REPORT_FILE);
            ExtentSparkReporter spark = new ExtentSparkReporter(html.toString());
            spark.config().setReportName(config.getReportName());
            spark.config().setDocumentTitle(config.getReportTitle());
            spark.config().setTheme("DARK".equals(config.getReportTheme()) ? Theme.DARK : Theme.STANDARD);
            spark.config().setTimeStampFormat("dd-MM-yyyy HH:mm:ss");
            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Environment", config.getEnv());
            extent.setSystemInfo("URL", safeUrl());
            extent.setSystemInfo("Browser", config.getBrowser() + (config.isHeadless() ? " (headless)" : ""));
            extent.setSystemInfo("Grid", String.valueOf(config.isRemoteEnabled()));
            extent.setSystemInfo("OS", System.getProperty("os.name"));
            extent.setSystemInfo("Java", System.getProperty("java.version"));
            extent.setSystemInfo("User", System.getProperty("user.name"));
            log.info("Extent report: {}", html);
        } else {
            log.info("Extent report disabled (report.enabled=false)");
        }
        initialised = true;
    }

    // reads the env URL without failing report creation
    private static String safeUrl() {
        try {
            return EnvDataManager.getUrl();
        } catch (Exception e) {
            log.warn("Could not read environment URL for the report: {}", e.getMessage());
            return "n/a";
        }
    }

    /** @return Extent instance, or null when the report is disabled */
    public static synchronized ExtentReports getExtent() {
        init();
        return extent;
    }

    /** @return this execution's report folder */
    public static synchronized Path getReportDir() {
        init();
        return reportDir;
    }

    /** @return screenshot folder inside the report folder */
    public static Path getScreenshotDir() {
        return getReportDir().resolve(FrameworkConstants.SCREENSHOT_FOLDER);
    }

    /** @return execution timestamp used in folder and file names */
    public static synchronized String getTimestamp() {
        init();
        return timestamp;
    }

    /** Writes the Extent report to disk. */
    public static synchronized void flush() {
        if (extent != null) {
            extent.flush();
            log.info("Extent report saved: {}", reportDir.resolve(FrameworkConstants.EXTENT_REPORT_FILE));
        }
    }
}
