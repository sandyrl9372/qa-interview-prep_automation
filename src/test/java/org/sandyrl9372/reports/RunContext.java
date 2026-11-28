package org.sandyrl9372.reports;

import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.sandyrl9372.constants.FrameworkConstants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Holds this execution's timestamp and report folder ({@code reports/Report_<timestamp>/}),
 * and writes the run's log file into that folder.
 */
public final class RunContext {

    private static final Logger log = LogManager.getLogger(RunContext.class);
    private static final String APPENDER_NAME = "ReportFolderFile";

    private static String timestamp;
    private static Path reportDir;
    private static Path logFile;

    private RunContext() {
    }

    /**
     * Creates the report folder, starts its log file and removes old report folders (once per run).
     * Called by ConfigManager as soon as the config is loaded.
     *
     * @param timestampFormat pattern from {@code report.timestamp.format}
     * @param reportsDir      root folder from {@code reports.dir}
     * @param keepLast        number of report folders to keep, 0 = all
     */
    public static synchronized void init(String timestampFormat, String reportsDir, int keepLast) {
        if (timestamp != null) {
            return;
        }
        timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern(timestampFormat));
        Path reportsRoot = Paths.get(FrameworkConstants.PROJECT_DIR, reportsDir);
        reportDir = reportsRoot.resolve(FrameworkConstants.REPORT_FOLDER_PREFIX + timestamp);
        try {
            Files.createDirectories(reportDir.resolve(FrameworkConstants.SCREENSHOT_FOLDER));
        } catch (IOException e) {
            log.error("Unable to create report folder {}", reportDir, e);
        }
        attachLogFile();
        deleteOldReports(reportsRoot, keepLast);
    }

    /** @return execution timestamp used in folder and file names */
    public static synchronized String getTimestamp() {
        return timestamp;
    }

    /** @return this execution's report folder */
    public static synchronized Path getReportDir() {
        return reportDir;
    }

    /** @return log file inside the report folder */
    public static synchronized Path getLogFile() {
        return logFile;
    }

    // adds a file appender writing to reports/Report_<ts>/automation_<ts>.log (same layout as the main log)
    private static void attachLogFile() {
        try {
            logFile = reportDir.resolve(FrameworkConstants.LOG_FILE_PREFIX + timestamp + ".log");
            LoggerContext context = (LoggerContext) LogManager.getContext(false);
            Configuration config = context.getConfiguration();
            Appender existing = config.getAppender("ExecutionFile");
            Layout<?> layout = existing != null ? existing.getLayout()
                    : PatternLayout.newBuilder().withConfiguration(config).withPattern("%d %-5level [%t] %c{1} - %msg%n").build();
            FileAppender appender = FileAppender.newBuilder()
                    .setName(APPENDER_NAME)
                    .withFileName(logFile.toString())
                    .withAppend(false)
                    .setLayout(layout)
                    .setConfiguration(config)
                    .build();
            appender.start();
            config.addAppender(appender);
            config.getLoggerConfig(FrameworkConstants.ROOT_PACKAGE).addAppender(appender, null, null);
            config.getRootLogger().addAppender(appender, null, null);
            context.updateLoggers();
            log.info("Log file: {}", logFile);
        } catch (Exception e) {
            log.warn("Could not create log file in report folder: {}", e.getMessage());
        }
    }

    // keeps only the newest N report folders (the current one included)
    private static void deleteOldReports(Path reportsRoot, int keepLast) {
        if (keepLast <= 0 || !Files.isDirectory(reportsRoot)) {
            return;
        }
        try (Stream<Path> dirs = Files.list(reportsRoot)) {
            List<Path> reports = dirs
                    .filter(p -> Files.isDirectory(p) && p.getFileName().toString().startsWith(FrameworkConstants.REPORT_FOLDER_PREFIX))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .toList();
            for (Path old : reports.stream().skip(keepLast).toList()) {
                if (!old.equals(reportDir)) {
                    FileUtils.deleteQuietly(old.toFile());
                    log.debug("Deleted old report folder {}", old);
                }
            }
        } catch (IOException e) {
            log.warn("Could not clean old report folders: {}", e.getMessage());
        }
    }
}
