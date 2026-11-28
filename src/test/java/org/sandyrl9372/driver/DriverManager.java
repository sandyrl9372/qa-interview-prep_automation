package org.sandyrl9372.driver;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.sandyrl9372.exceptions.FrameworkException;

/**
 * Holds one WebDriver per thread so tests can run in parallel safely.
 */
public final class DriverManager {

    private static final Logger log = LogManager.getLogger(DriverManager.class);
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();
    private static final ThreadLocal<String> BROWSER = new ThreadLocal<>();

    private DriverManager() {
    }

    /**
     * Returns the driver of the current thread.
     *
     * @return current WebDriver
     * @throws FrameworkException if no browser was started on this thread
     */
    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new FrameworkException("No WebDriver for thread '" + Thread.currentThread().getName()
                    + "'. Start the browser first (BaseTest does this before each test).");
        }
        return driver;
    }

    /** @return true when a driver exists for the current thread */
    public static boolean hasDriver() {
        return DRIVER.get() != null;
    }

    /**
     * Stores the driver for the current thread.
     *
     * @param driver  started driver
     * @param browser browser name, used in reports
     */
    public static void setDriver(WebDriver driver, String browser) {
        DRIVER.set(driver);
        BROWSER.set(browser);
        log.debug("Driver stored for thread {}", Thread.currentThread().getName());
    }

    /** @return browser name of the current thread, or empty string */
    public static String getBrowserName() {
        return BROWSER.get() == null ? "" : BROWSER.get();
    }

    /** Quits the browser of the current thread and clears it. */
    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
                log.info("Browser closed ({})", getBrowserName());
            } catch (Exception e) {
                log.warn("Error while closing browser: {}", e.getMessage());
            } finally {
                DRIVER.remove();
                BROWSER.remove();
            }
        }
    }
}
