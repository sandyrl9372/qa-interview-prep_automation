package org.sandyrl9372.config;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.config.Configurator;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.enums.BrowserType;
import org.sandyrl9372.enums.ScreenshotEvent;
import org.sandyrl9372.exceptions.FrameworkException;
import org.sandyrl9372.reports.RunContext;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Singleton that reads {@code config.properties}; any key can be overridden with {@code -Dkey=value}.
 */
public final class ConfigManager {

    private static final Logger log = LogManager.getLogger(ConfigManager.class);
    private static volatile ConfigManager instance;

    private final Properties properties = new Properties();
    // keys already reported as missing, so each warning is logged only once
    private final Set<String> warnedKeys = ConcurrentHashMap.newKeySet();
    private volatile Set<ScreenshotEvent> screenshotEvents;

    private ConfigManager() {
        load();
        applyLogLevel();
        // creates reports/Report_<timestamp>/ and its log file before anything else is logged
        RunContext.init(getReportTimestampFormat(), getReportsDir(), getReportKeepLast());
        log.info("Config loaded -> env={}, browser={}, headless={}, remote={}, parallel={} ({} threads, mode={})",
                getEnv(), getBrowser(), isHeadless(), isRemoteEnabled(), isParallelEnabled(),
                getParallelThreadCount(), getParallelMode());
    }

    /**
     * Returns the single shared instance, loading the config on first use.
     *
     * @return config manager
     * @throws FrameworkException if config.properties cannot be read
     */
    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    instance = new ConfigManager();
                }
            }
        }
        return instance;
    }

    // loads config.properties from the classpath, falling back to the source folder
    private void load() {
        try (InputStream in = openConfigStream()) {
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            log.debug("Loaded {} keys from config.properties", properties.size());
        } catch (IOException e) {
            log.error("Unable to read config.properties", e);
            throw new FrameworkException("Unable to read config.properties", e);
        }
    }

    // opens the config file stream from classpath or disk
    private InputStream openConfigStream() throws IOException {
        InputStream in = ConfigManager.class.getClassLoader().getResourceAsStream(FrameworkConstants.CONFIG_CLASSPATH);
        if (in != null) {
            return in;
        }
        if (Files.exists(FrameworkConstants.CONFIG_FILE)) {
            return Files.newInputStream(FrameworkConstants.CONFIG_FILE);
        }
        log.error("config.properties not found on classpath or at {}", FrameworkConstants.CONFIG_FILE);
        throw new FrameworkException("config.properties not found at " + FrameworkConstants.CONFIG_FILE);
    }

    // sets the framework logger level from log.level
    private void applyLogLevel() {
        String value = get("log.level", "INFO").toUpperCase(Locale.ROOT);
        Level level = Level.toLevel(value, null);
        if (level == null) {
            log.warn("Invalid log.level '{}', using INFO", value);
            level = Level.INFO;
        }
        Configurator.setLevel(FrameworkConstants.ROOT_PACKAGE, level);
    }

    /**
     * Returns a value: {@code -D} system property first, then config file, then the default.
     *
     * @param key          config key
     * @param defaultValue value used when the key is missing
     * @return resolved value (inline {@code # comments} removed)
     */
    public String get(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = properties.getProperty(key);
        }
        value = stripInlineComment(value);
        if (value == null || value.isBlank()) {
            if (warnedKeys.add(key)) {
                log.warn("Config key '{}' missing, using default '{}'", key, defaultValue);
            }
            return defaultValue;
        }
        return value;
    }

    // removes trailing "   # comment" from a property value
    private static String stripInlineComment(String value) {
        if (value == null) {
            return null;
        }
        return value.replaceAll("\\s+#.*$", "").trim();
    }

    // reads an int value, falling back to the default on bad input
    private int getInt(String key, int defaultValue) {
        String value = get(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.warn("Config key '{}' has invalid number '{}', using default {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    // reads a boolean value
    private boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }

    // ---------- Environment ----------

    /** @return selected environment, e.g. {@code qa} */
    public String getEnv() {
        return get("env", "qa").toLowerCase(Locale.ROOT);
    }

    // ---------- Browser ----------

    /** @return browser name from config, e.g. {@code chrome} */
    public String getBrowser() {
        return get("browser", "chrome").toLowerCase(Locale.ROOT);
    }

    /**
     * @return browser from config as an enum
     * @throws FrameworkException if the browser is not supported
     */
    public BrowserType getBrowserType() {
        return BrowserType.from(getBrowser());
    }

    /** @return true when the browser runs without a window */
    public boolean isHeadless() {
        return getBoolean("headless", false);
    }

    /** @return true when the browser window should be maximized */
    public boolean isBrowserMaximize() {
        return getBoolean("browser.maximize", true);
    }

    /** @return window size such as {@code 1920x1080}, used in headless runs */
    public String getBrowserWindowSize() {
        return get("browser.window.size", "1920x1080");
    }

    /** @return true when the browser starts in incognito/private mode */
    public boolean isBrowserIncognito() {
        return getBoolean("browser.incognito", false);
    }

    /** @return true when tests run on Selenium Grid */
    public boolean isRemoteEnabled() {
        return getBoolean("remote.enabled", false);
    }

    /** @return Selenium Grid URL */
    public String getRemoteGridUrl() {
        return get("remote.grid.url", "http://localhost:4444");
    }

    // ---------- Waits ----------

    /** @return implicit wait in seconds (keep 0) */
    public int getImplicitWait() {
        return getInt("implicit.wait", 0);
    }

    /** @return explicit wait in seconds */
    public int getExplicitWait() {
        return getInt("explicit.wait", 15);
    }

    /** @return page load timeout in seconds */
    public int getPageLoadTimeout() {
        return getInt("page.load.timeout", 30);
    }

    /** @return script timeout in seconds */
    public int getScriptTimeout() {
        return getInt("script.timeout", 30);
    }

    /** @return wait polling interval in milliseconds */
    public int getPollingIntervalMs() {
        return getInt("polling.interval.ms", 500);
    }

    // ---------- Highlight ----------

    /** @return true when elements are highlighted before each action */
    public boolean isHighlightElement() {
        return getBoolean("highlight.element", true);
    }

    /** @return CSS colour used for highlighting */
    public String getHighlightColor() {
        return get("highlight.color", "red");
    }

    /** @return how long the highlight stays, in milliseconds */
    public int getHighlightDurationMs() {
        return getInt("highlight.duration.ms", 300);
    }

    // ---------- Retry ----------

    /** @return true when failed tests are retried */
    public boolean isRetryEnabled() {
        return getBoolean("retry.enabled", true);
    }

    /** @return maximum retries per failed test */
    public int getRetryCount() {
        return getInt("retry.count", 1);
    }

    // ---------- Parallel ----------

    /** @return true when tests run in parallel */
    public boolean isParallelEnabled() {
        return getBoolean("parallel.enabled", true);
    }

    /** @return parallel mode: {@code methods}, {@code classes} or {@code tests} */
    public String getParallelMode() {
        return get("parallel.mode", "methods").toLowerCase(Locale.ROOT);
    }

    /** @return number of parallel test threads */
    public int getParallelThreadCount() {
        return getInt("parallel.thread.count", 3);
    }

    /** @return true when DataProvider rows run in parallel */
    public boolean isDataProviderParallel() {
        return getBoolean("dataprovider.parallel", false);
    }

    /** @return number of DataProvider threads */
    public int getDataProviderThreadCount() {
        return getInt("dataprovider.thread.count", 3);
    }

    // ---------- Paths ----------

    /** @return test data folder */
    public String getTestDataDir() {
        return get("testdata.dir", "src/test/resources/testdata");
    }

    /** @return root folder for report folders */
    public String getReportsDir() {
        return get("reports.dir", "reports");
    }

    /** @return log folder */
    public String getLogsDir() {
        return get("logs.dir", "logs");
    }

    /** @return browser download folder */
    public String getDownloadDir() {
        return get("download.dir", "downloads");
    }

    /** @return folder holding sample files for upload tests */
    public String getUploadDir() {
        return get("upload.dir", "src/test/resources/uploads");
    }

    // ---------- Extent report ----------

    /** @return true when the Extent HTML report is generated */
    public boolean isReportEnabled() {
        return getBoolean("report.enabled", true);
    }

    /** @return report name shown in the Extent header */
    public String getReportName() {
        return get("report.name", "QA Interview Prep Automation");
    }

    /** @return HTML document title of the report */
    public String getReportTitle() {
        return get("report.title", "Test Execution Report");
    }

    /** @return report theme: {@code STANDARD} or {@code DARK} */
    public String getReportTheme() {
        return get("report.theme", "DARK").toUpperCase(Locale.ROOT);
    }

    /** @return timestamp pattern used for report/screenshot names */
    public String getReportTimestampFormat() {
        return get("report.timestamp.format", FrameworkConstants.DEFAULT_TIMESTAMP_FORMAT);
    }

    /** @return number of report folders to keep, 0 = keep all */
    public int getReportKeepLast() {
        return getInt("report.keep.last", 10);
    }

    // ---------- PDF ----------

    /** @return true when a PDF report is generated at the end of the run */
    public boolean isReportPdfEnabled() {
        return getBoolean("report.pdf.enabled", true);
    }

    // ---------- Screenshots ----------

    /**
     * Parses {@code screenshot.on} (comma separated). Invalid values are logged and fall back to HARD_FAIL.
     *
     * @return enabled screenshot events (ALL expanded, NONE = empty)
     */
    public Set<ScreenshotEvent> getScreenshotEvents() {
        if (screenshotEvents == null) {
            screenshotEvents = parseScreenshotEvents(get("screenshot.on", "HARD_FAIL"));
        }
        return screenshotEvents;
    }

    // converts the comma separated screenshot.on value into a set of events
    private Set<ScreenshotEvent> parseScreenshotEvents(String raw) {
        EnumSet<ScreenshotEvent> events = EnumSet.noneOf(ScreenshotEvent.class);
        boolean invalid = false;
        for (String part : raw.split(",")) {
            String token = part.trim().toUpperCase(Locale.ROOT);
            if (token.isEmpty()) {
                continue;
            }
            try {
                events.add(ScreenshotEvent.valueOf(token));
            } catch (IllegalArgumentException e) {
                invalid = true;
                log.warn("Invalid screenshot.on value '{}' ignored", token);
            }
        }
        if (events.contains(ScreenshotEvent.NONE)) {
            return Collections.unmodifiableSet(EnumSet.noneOf(ScreenshotEvent.class));
        }
        if (events.contains(ScreenshotEvent.ALL)) {
            events = EnumSet.of(ScreenshotEvent.HARD_FAIL, ScreenshotEvent.SOFT_FAIL, ScreenshotEvent.ASSERT_PASS,
                    ScreenshotEvent.TEST_PASS_END, ScreenshotEvent.CHECKPOINT);
        }
        if (events.isEmpty() && invalid) {
            log.warn("No valid screenshot.on value found, falling back to HARD_FAIL");
            events.add(ScreenshotEvent.HARD_FAIL);
        }
        log.debug("Screenshot events enabled: {}", events);
        return Collections.unmodifiableSet(events);
    }

    // ---------- Logging ----------

    /** @return log level name, e.g. {@code INFO} */
    public String getLogLevel() {
        return get("log.level", "INFO").toUpperCase(Locale.ROOT);
    }
}
