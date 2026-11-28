package org.sandyrl9372.listeners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.reports.ExtentManager;
import org.sandyrl9372.reports.PdfReportGenerator;
import org.sandyrl9372.reports.ReportDataStore;
import org.testng.IAlterSuiteListener;
import org.testng.IExecutionListener;
import org.testng.xml.XmlSuite;
import org.testng.xml.XmlTest;

import java.nio.file.Path;
import java.util.List;

/**
 * Applies parallel settings from config to the suite at runtime, and creates/finishes
 * the Extent and PDF reports around the whole execution.
 */
public class SuiteListener implements IAlterSuiteListener, IExecutionListener {

    private static final Logger log = LogManager.getLogger(SuiteListener.class);

    @Override
    public void alter(List<XmlSuite> suites) {
        ConfigManager config = ConfigManager.getInstance();
        for (XmlSuite suite : suites) {
            suite.setDataProviderThreadCount(config.getDataProviderThreadCount());
            if (!config.isParallelEnabled()) {
                suite.setParallel(XmlSuite.ParallelMode.NONE);
                suite.setThreadCount(1);
                for (XmlTest test : suite.getTests()) {
                    test.setParallel(XmlSuite.ParallelMode.NONE);
                }
                log.info("Suite '{}': parallel disabled, tests run one by one", suite.getName());
                continue;
            }
            if ("true".equalsIgnoreCase(suite.getParameter(FrameworkConstants.SUITE_PARALLEL_LOCKED))) {
                log.info("Suite '{}': keeping suite parallel={} threads={}", suite.getName(), suite.getParallel(), suite.getThreadCount());
                continue;
            }
            XmlSuite.ParallelMode mode = XmlSuite.ParallelMode.getValidParallel(config.getParallelMode());
            suite.setParallel(mode);
            suite.setThreadCount(config.getParallelThreadCount());
            log.info("Suite '{}': parallel={} threads={} dataProviderThreads={}", suite.getName(), mode,
                    config.getParallelThreadCount(), config.getDataProviderThreadCount());
        }
    }

    @Override
    public void onExecutionStart() {
        ReportDataStore.markStart();
        ConfigManager config = ConfigManager.getInstance();
        log.info("===== Execution started: env={}, browser={}, headless={} =====", config.getEnv(), config.getBrowser(), config.isHeadless());
        ExtentManager.init();
        log.info("Report folder: {}", ExtentManager.getReportDir());
    }

    @Override
    public void onExecutionFinish() {
        ReportDataStore.markEnd();
        try {
            ExtentManager.flush();
        } catch (Exception e) {
            log.warn("Extent report flush failed: {}", e.getMessage(), e);
        }
        Path pdf = PdfReportGenerator.generate();
        if (pdf != null) {
            log.info("PDF report: {}", pdf);
        }
        log.info("===== Execution finished =====");
    }
}
