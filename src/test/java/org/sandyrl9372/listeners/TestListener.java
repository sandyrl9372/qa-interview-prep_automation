package org.sandyrl9372.listeners;

import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.markuputils.ExtentColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.enums.ScreenshotEvent;
import org.sandyrl9372.models.TestDataRecord;
import org.sandyrl9372.reports.ExtentLogger;
import org.sandyrl9372.reports.ExtentTestManager;
import org.sandyrl9372.reports.PdfReportGenerator;
import org.sandyrl9372.reports.ReportDataStore;
import org.sandyrl9372.reports.TestRecord;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.IRetryAnalyzer;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.annotations.Test;

import java.lang.reflect.Method;

import java.util.Arrays;

/**
 * Starts/ends tests in the logs and reports, checks soft assertions after each test,
 * takes HARD_FAIL / TEST_PASS_END screenshots and handles retried attempts.
 */
public class TestListener implements ITestListener, IInvokedMethodListener {

    private static final Logger log = LogManager.getLogger(TestListener.class);
    private static final String SOFT_ONLY = "fw.softOnly";

    /**
     * Starts logging/reporting for a test; does nothing if this thread already started it.
     *
     * @param result TestNG result of the test method
     */
    public static void startTest(ITestResult result) {
        String className = result.getTestClass() == null ? "" : result.getTestClass().getRealClass().getSimpleName();
        start(testName(result.getMethod().getMethodName(), result.getParameters(), result.getTestContext()),
                className, browserOf(result.getTestContext()), result.getMethod().getDescription(), result.getParameters());
    }

    /**
     * Starts logging/reporting from {@code @BeforeMethod}, so setup steps (browser launch) carry the test name.
     *
     * @param method  test method about to run
     * @param params  its DataProvider parameters
     * @param context current test context
     */
    public static void startTest(Method method, Object[] params, ITestContext context) {
        Test test = method.getAnnotation(Test.class);
        start(testName(method.getName(), params, context), method.getDeclaringClass().getSimpleName(),
                browserOf(context), test == null ? "" : test.description(), params);
    }

    // shared start logic, once per test attempt per thread
    private static void start(String name, String className, String browser, String description, Object[] params) {
        if (ReportDataStore.current() != null) {
            return;
        }
        ThreadContext.put(FrameworkConstants.LOG_TEST_NAME_KEY, name);
        AssertionUtils.clearSoftAssertions();
        ExtentTestManager.createTest(name, description, className, browser);
        ReportDataStore.start(name, className, browser);
        log.info("Test started: {}", name);
        log.debug("Thread: {}, parameters: {}", Thread.currentThread().getName(), Arrays.toString(params));
    }

    @Override
    public void onTestStart(ITestResult result) {
        startTest(result);
    }

    @Override
    public void beforeInvocation(IInvokedMethod method, ITestResult result) {
        if (method.isTestMethod()) {
            startTest(result);
        }
    }

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (!method.isTestMethod()) {
            return;
        }
        // soft assertions are checked automatically after every test
        if (AssertionUtils.hasSoftFailures()) {
            try {
                AssertionUtils.assertAll();
            } catch (AssertionError e) {
                if (result.getStatus() == ITestResult.SUCCESS) {
                    result.setStatus(ITestResult.FAILURE);
                    result.setThrowable(e);
                    result.setAttribute(SOFT_ONLY, Boolean.TRUE);
                } else {
                    log.error("Soft assertion failures also found: {}", e.getMessage());
                }
            }
        }
        // screenshots are taken here because the browser is still open (before @AfterMethod)
        if (result.getStatus() == ITestResult.FAILURE && result.getAttribute(SOFT_ONLY) == null) {
            ScreenshotUtils.capture(ScreenshotEvent.HARD_FAIL, "Test failed: " + shortMessage(result.getThrowable()));
        } else if (result.getStatus() == ITestResult.SUCCESS) {
            ScreenshotUtils.capture(ScreenshotEvent.TEST_PASS_END, "Test passed");
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentLogger.label(Status.PASS, "TEST PASSED", ExtentColor.GREEN);
        endTest(result, "PASS");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        startTest(result);
        Throwable error = result.getThrowable();
        log.error("Test failed: {} - {}", testName(result), shortMessage(error), error);
        ExtentLogger.exception(error);
        ExtentLogger.label(Status.FAIL, "TEST FAILED", ExtentColor.RED);
        TestRecord record = ReportDataStore.current();
        if (record != null && error != null) {
            record.setErrorMessage(shortMessage(error));
            record.setStackTrace(PdfReportGenerator.shortStackTrace(error));
        }
        endTest(result, "FAIL");
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        startTest(result);
        if (result.wasRetried()) {
            log.warn("Attempt failed, test will be retried: {} - {}", testName(result), shortMessage(result.getThrowable()));
            ExtentTestManager.removeCurrentTest();
            ReportDataStore.remove(ReportDataStore.current());
            clearThread();
            return;
        }
        String reason = shortMessage(result.getThrowable());
        log.warn("Test skipped: {} - {}", testName(result), reason);
        ExtentLogger.skip("Skipped: " + reason);
        TestRecord record = ReportDataStore.current();
        if (record != null) {
            record.setErrorMessage(reason);
        }
        endTest(result, "SKIP");
    }

    // final logging and bookkeeping for a test
    private void endTest(ITestResult result, String status) {
        TestRecord record = ReportDataStore.current();
        long duration = result.getEndMillis() - result.getStartMillis();
        if (record != null) {
            record.setStatus(status);
            record.setDurationMs(Math.max(duration, 0));
            record.setRetryCount(retryCount(result));
        }
        log.info("Test finished: {} - {} ({} ms)", testName(result), status, duration);
        clearThread();
    }

    // clears per-thread test state (the log test name stays until BaseTest teardown, see endLogContext)
    private static void clearThread() {
        ExtentTestManager.unload();
        ReportDataStore.unload();
    }

    /** Removes the test name from log lines; called after the browser is closed. */
    public static void endLogContext() {
        ThreadContext.remove(FrameworkConstants.LOG_TEST_NAME_KEY);
    }

    // retries done for this test (from its analyzer)
    private static int retryCount(ITestResult result) {
        IRetryAnalyzer analyzer = result.getMethod().getRetryAnalyzer(result);
        return analyzer instanceof RetryAnalyzer r ? r.getAttempts() : 0;
    }

    // method name plus data label and browser
    private static String testName(ITestResult result) {
        return testName(result.getMethod().getMethodName(), result.getParameters(), result.getTestContext());
    }

    // method name plus data label and browser
    private static String testName(String methodName, Object[] params, ITestContext context) {
        StringBuilder name = new StringBuilder(methodName);
        if (params != null && params.length > 0) {
            if (params[0] instanceof TestDataRecord record) {
                name.append(" [").append(record.label()).append("]");
            } else {
                name.append(" ").append(Arrays.toString(params));
            }
        }
        String xmlBrowser = xmlBrowser(context);
        if (xmlBrowser != null) {
            name.append(" (").append(xmlBrowser).append(")");
        }
        return name.toString();
    }

    // browser used by the test (suite parameter or config)
    private static String browserOf(ITestContext context) {
        String xmlBrowser = xmlBrowser(context);
        return xmlBrowser != null ? xmlBrowser : ConfigManager.getInstance().getBrowser();
    }

    // "browser" parameter of the current <test> in the suite xml, or null
    private static String xmlBrowser(ITestContext context) {
        if (context == null || context.getCurrentXmlTest() == null) {
            return null;
        }
        String value = context.getCurrentXmlTest().getParameter("browser");
        return value == null || value.isBlank() ? null : value;
    }

    // first line of a throwable message
    private static String shortMessage(Throwable t) {
        if (t == null) {
            return "no details";
        }
        String msg = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
        int nl = msg.indexOf('\n');
        return nl > 0 && !(t instanceof AssertionError) ? msg.substring(0, nl) : msg;
    }
}
