package org.sandyrl9372.driver;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.FirefoxProfile;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.enums.BrowserType;
import org.sandyrl9372.exceptions.FrameworkException;

import java.io.File;
import java.net.URI;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Creates Chrome, Firefox or Edge drivers (local or Selenium Grid) using the settings in config.
 */
public final class BrowserFactory {

    private static final Logger log = LogManager.getLogger(BrowserFactory.class);
    // a browser that fails to start (e.g. first-run hiccup) is tried once more
    private static final int LAUNCH_ATTEMPTS = 2;

    private BrowserFactory() {
    }

    /**
     * Starts a browser, applies timeouts/window settings and stores it in {@link DriverManager}.
     *
     * @param browserName browser to start ({@code chrome}, {@code firefox}, {@code edge}); null uses config
     * @return started driver
     * @throws FrameworkException if the browser cannot be started
     */
    public static WebDriver launch(String browserName) {
        ConfigManager config = ConfigManager.getInstance();
        BrowserType type = BrowserType.from(browserName == null || browserName.isBlank() ? config.getBrowser() : browserName);
        log.debug("Launching {} (headless={}, remote={}) on thread {}", type, config.isHeadless(),
                config.isRemoteEnabled(), Thread.currentThread().getName());
        for (int attempt = 1; ; attempt++) {
            try {
                Capabilities options = buildOptions(type, config);
                WebDriver driver = config.isRemoteEnabled()
                        ? createRemote(options, config.getRemoteGridUrl())
                        : createLocal(type, options);
                applySettings(driver, config);
                DriverManager.setDriver(driver, type.name().toLowerCase());
                log.info("Browser launched: {}{}{}", type, config.isHeadless() ? " (headless)" : "",
                        config.isRemoteEnabled() ? " on Grid " + config.getRemoteGridUrl() : "");
                return driver;
            } catch (Exception e) {
                if (attempt < LAUNCH_ATTEMPTS) {
                    log.warn("Launching {} failed (attempt {}/{}), trying again: {}", type, attempt, LAUNCH_ATTEMPTS,
                            e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage().lines().findFirst().orElse(""));
                    continue;
                }
                log.error("Failed to launch {} browser", type, e);
                throw new FrameworkException("Failed to launch " + type + " browser: " + e.getMessage(), e);
            }
        }
    }

    // builds browser options from config
    private static Capabilities buildOptions(BrowserType type, ConfigManager config) {
        String downloadDir = Paths.get(FrameworkConstants.PROJECT_DIR, config.getDownloadDir()).toAbsolutePath().toString();
        new File(downloadDir).mkdirs();
        String size = config.getBrowserWindowSize().replace('x', ',').replace('X', ',');
        return switch (type) {
            case CHROME -> {
                ChromeOptions o = new ChromeOptions();
                if (config.isHeadless()) {
                    o.addArguments("--headless=new", "--window-size=" + size);
                }
                if (config.isBrowserIncognito()) {
                    o.addArguments("--incognito");
                }
                o.addArguments("--disable-notifications", "--remote-allow-origins=*");
                o.addArguments(ciArguments());
                o.setExperimentalOption("prefs", downloadPrefs(downloadDir));
                yield o;
            }
            case EDGE -> {
                EdgeOptions o = new EdgeOptions();
                if (config.isHeadless()) {
                    o.addArguments("--headless=new", "--window-size=" + size);
                }
                if (config.isBrowserIncognito()) {
                    o.addArguments("--inprivate");
                }
                o.addArguments("--disable-notifications");
                o.addArguments(ciArguments());
                o.setExperimentalOption("prefs", downloadPrefs(downloadDir));
                yield o;
            }
            case FIREFOX -> {
                FirefoxOptions o = new FirefoxOptions();
                if (config.isHeadless()) {
                    String[] wh = size.split(",");
                    o.addArguments("-headless", "--width=" + wh[0].trim(), "--height=" + wh[1].trim());
                }
                if (config.isBrowserIncognito()) {
                    o.addArguments("-private");
                }
                FirefoxProfile profile = new FirefoxProfile();
                profile.setPreference("browser.download.folderList", 2);
                profile.setPreference("browser.download.dir", downloadDir);
                profile.setPreference("browser.helperApps.neverAsk.saveToDisk", "application/pdf,application/octet-stream,text/csv");
                o.setProfile(profile);
                yield o;
            }
        };
    }

    // extra Chromium flags for Linux CI runners (GitHub Actions sets CI=true); none locally
    private static java.util.List<String> ciArguments() {
        if (System.getenv("CI") == null) {
            return java.util.List.of();
        }
        log.debug("CI detected: adding --no-sandbox and --disable-dev-shm-usage");
        return java.util.List.of("--no-sandbox", "--disable-dev-shm-usage");
    }

    // Chromium download preferences
    private static Map<String, Object> downloadPrefs(String downloadDir) {
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("download.default_directory", downloadDir);
        prefs.put("download.prompt_for_download", false);
        prefs.put("profile.default_content_settings.popups", 0);
        return prefs;
    }

    // starts a local driver (Selenium Manager downloads the driver binary)
    private static WebDriver createLocal(BrowserType type, Capabilities options) {
        return switch (type) {
            case CHROME -> new ChromeDriver((ChromeOptions) options);
            case FIREFOX -> new FirefoxDriver((FirefoxOptions) options);
            case EDGE -> new EdgeDriver((EdgeOptions) options);
        };
    }

    // starts a RemoteWebDriver on Selenium Grid with local file upload support
    private static WebDriver createRemote(Capabilities options, String gridUrl) throws Exception {
        log.debug("Connecting to Selenium Grid at {}", gridUrl);
        RemoteWebDriver driver = new RemoteWebDriver(URI.create(gridUrl).toURL(), options);
        driver.setFileDetector(new LocalFileDetector());
        return driver;
    }

    // applies timeouts and window size
    private static void applySettings(WebDriver driver, ConfigManager config) {
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(config.getImplicitWait()));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(config.getPageLoadTimeout()));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(config.getScriptTimeout()));
        if (!config.isHeadless() && config.isBrowserMaximize()) {
            driver.manage().window().maximize();
        }
        log.debug("Timeouts set: implicit={}s, pageLoad={}s, script={}s", config.getImplicitWait(),
                config.getPageLoadTimeout(), config.getScriptTimeout());
    }
}
