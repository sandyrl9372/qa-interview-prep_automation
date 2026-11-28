package org.sandyrl9372.constants;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Fixed values and file paths used across the framework.
 */
public final class FrameworkConstants {

    private FrameworkConstants() {
    }

    /** Project root (Maven runs tests from the project base directory). */
    public static final String PROJECT_DIR = System.getProperty("user.dir");

    /** Classpath location of the main configuration file. */
    public static final String CONFIG_CLASSPATH = "config/config.properties";

    /** File-system fallback location of the main configuration file. */
    public static final Path CONFIG_FILE = Paths.get(PROJECT_DIR, "src", "test", "resources", "config", "config.properties");

    /** Environment data file name inside {@code testdata.dir}. */
    public static final String ENV_DATA_FILE = "env_data.json";

    /** Default timestamp format when {@code report.timestamp.format} is missing. */
    public static final String DEFAULT_TIMESTAMP_FORMAT = "dd-MM-yyyy_HH-mm-ss";

    /** Prefix of every per-execution report folder. */
    public static final String REPORT_FOLDER_PREFIX = "Report_";

    /** Extent HTML report file name inside the report folder. */
    public static final String EXTENT_REPORT_FILE = "ExtentReport.html";

    /** PDF report file name prefix inside the report folder. */
    public static final String PDF_REPORT_PREFIX = "TestReport_";

    /** Log file name prefix (inside the report folder and logs.dir). */
    public static final String LOG_FILE_PREFIX = "automation_";

    /** Screenshot sub-folder inside the report folder. */
    public static final String SCREENSHOT_FOLDER = "screenshots";

    /** Log4j2 ThreadContext key that holds the running test name. */
    public static final String LOG_TEST_NAME_KEY = "testName";

    /** Root package of the framework (its logger level comes from {@code log.level}). */
    public static final String ROOT_PACKAGE = "org.sandyrl9372";

    /** Value that marks a test data record as runnable. */
    public static final String RUN_YES = "Y";

    /** How many times an action is retried after a StaleElementReferenceException. */
    public static final int STALE_ELEMENT_RETRIES = 2;

    /** Text shown instead of secret values in logs and reports. */
    public static final String MASK = "****";

    /** Suite parameter that keeps the suite's own parallel mode instead of the config value. */
    public static final String SUITE_PARALLEL_LOCKED = "suite.parallel.locked";
}
