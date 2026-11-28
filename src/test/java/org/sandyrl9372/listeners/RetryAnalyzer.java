package org.sandyrl9372.listeners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.config.ConfigManager;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Retries a failed test up to {@code retry.count} times when {@code retry.enabled=true}.
 * Applied to every test automatically by {@link AnnotationTransformer}.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger log = LogManager.getLogger(RetryAnalyzer.class);
    private int attempts;

    @Override
    public boolean retry(ITestResult result) {
        ConfigManager config = ConfigManager.getInstance();
        if (config.isRetryEnabled() && attempts < config.getRetryCount()) {
            attempts++;
            log.warn("Retrying {} - attempt {}/{}", result.getMethod().getMethodName(), attempts, config.getRetryCount());
            return true;
        }
        return false;
    }

    /** @return how many retries have been done so far */
    public int getAttempts() {
        return attempts;
    }
}
