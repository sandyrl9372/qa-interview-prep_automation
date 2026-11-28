package org.sandyrl9372.base;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.sandyrl9372.config.EnvDataManager;
import org.sandyrl9372.driver.BrowserFactory;
import org.sandyrl9372.driver.DriverManager;
import org.sandyrl9372.listeners.TestListener;
import org.sandyrl9372.pages.PageObjectManager;
import org.sandyrl9372.utils.WebDriverUtils;
import org.testng.ITestContext;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import java.lang.reflect.Method;

/**
 * Parent of all tests: launches the browser and opens the environment URL before each test, quits after.
 */
public abstract class BaseTest {

    private static final Logger log = LogManager.getLogger(BaseTest.class);
    private final ThreadLocal<PageObjectManager> pages = new ThreadLocal<>();

    /**
     * Starts the browser (suite {@code browser} parameter wins over config) and opens the app.
     *
     * @param browser browser from testng.xml, optional
     * @param method  test method about to run (injected by TestNG)
     * @param params  its DataProvider parameters (injected by TestNG)
     * @param context current test context (injected by TestNG)
     */
    @BeforeMethod(alwaysRun = true)
    @Parameters("browser")
    public void setUp(@Optional String browser, Method method, Object[] params, ITestContext context) {
        TestListener.startTest(method, params, context);
        WebDriver driver = BrowserFactory.launch(browser);
        new WebDriverUtils(driver).openUrl(EnvDataManager.getUrl());
        pages.set(new PageObjectManager(driver));
    }

    /** Quits the browser of this thread. */
    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        DriverManager.quitDriver();
        pages.remove();
        log.debug("Teardown complete on thread {}", Thread.currentThread().getName());
        TestListener.endLogContext();
    }

    /** @return page objects for the current test */
    protected PageObjectManager pages() {
        return pages.get();
    }

    /** @return WebDriverUtils for the current test's driver */
    protected WebDriverUtils utils() {
        return new WebDriverUtils(DriverManager.getDriver());
    }

    /** @return driver of the current test */
    protected WebDriver driver() {
        return DriverManager.getDriver();
    }
}
