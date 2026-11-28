package org.sandyrl9372.listeners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.config.ConfigManager;
import org.testng.IAnnotationTransformer;
import org.testng.annotations.IDataProviderAnnotation;
import org.testng.annotations.ITestAnnotation;
import org.testng.internal.annotations.DisabledRetryAnalyzer;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Adds {@link RetryAnalyzer} to every test and applies {@code dataprovider.parallel} to every DataProvider.
 */
public class AnnotationTransformer implements IAnnotationTransformer {

    private static final Logger log = LogManager.getLogger(AnnotationTransformer.class);

    @Override
    @SuppressWarnings("rawtypes")
    public void transform(ITestAnnotation annotation, Class testClass, Constructor testConstructor, Method testMethod) {
        ConfigManager config = ConfigManager.getInstance();
        Class<?> current = annotation.getRetryAnalyzerClass();
        if (config.isRetryEnabled() && (current == null || current == DisabledRetryAnalyzer.class)) {
            annotation.setRetryAnalyzer(RetryAnalyzer.class);
            if (testMethod != null) {
                log.debug("Retry analyzer added to {}", testMethod.getName());
            }
        }
    }

    @Override
    public void transform(IDataProviderAnnotation annotation, Method method) {
        boolean parallel = ConfigManager.getInstance().isDataProviderParallel();
        annotation.setParallel(parallel);
        log.debug("DataProvider {} parallel={}", method.getName(), parallel);
    }
}
