package org.sandyrl9372.reports;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Builds the end-of-run PDF report ({@code TestReport_<timestamp>.pdf}) with OpenPDF.
 */
public final class PdfReportGenerator {

    private static final Logger log = LogManager.getLogger(PdfReportGenerator.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final Color GREEN = new Color(46, 160, 67);
    private static final Color RED = new Color(207, 34, 46);
    private static final Color AMBER = new Color(191, 135, 0);
    private static final Color HEADER_BG = new Color(36, 41, 47);
    private static final int STACK_LINES = 8;

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Font.NORMAL);
    private static final Font H2 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, Font.NORMAL);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL);
    private static final Font SMALL = FontFactory.getFont(FontFactory.COURIER, 7, Font.NORMAL);
    private static final Font WHITE_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL, Color.WHITE);

    private PdfReportGenerator() {
    }

    /**
     * Generates the PDF report in the current report folder. Never throws: problems are logged as warnings.
     *
     * @return path of the PDF, or null when disabled or generation failed
     */
    public static Path generate() {
        ConfigManager config = ConfigManager.getInstance();
        if (!config.isReportPdfEnabled()) {
            log.info("PDF report disabled (report.pdf.enabled=false)");
            return null;
        }
        Path pdf = ExtentManager.getReportDir()
                .resolve(FrameworkConstants.PDF_REPORT_PREFIX + ExtentManager.getTimestamp() + ".pdf");
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try (OutputStream out = new FileOutputStream(pdf.toFile())) {
            PdfWriter.getInstance(document, out);
            document.open();
            List<TestRecord> records = ReportDataStore.all();
            addHeader(document, config);
            addSummary(document, records);
            addResultsTable(document, records);
            addDetails(document, records);
            document.close();
            log.info("PDF report saved: {}", pdf);
            return pdf;
        } catch (Exception e) {
            log.warn("PDF report could not be generated: {}", e.getMessage(), e);
            return null;
        } finally {
            if (document.isOpen()) {
                try {
                    document.close();
                } catch (Exception ignored) {
                    // document already broken; nothing else to do
                }
            }
        }
    }

    // project/environment/timing header
    private static void addHeader(Document doc, ConfigManager config) {
        doc.add(new Paragraph(config.getReportName(), TITLE));
        doc.add(new Paragraph(config.getReportTitle(), NORMAL));
        doc.add(Chunk.NEWLINE);
        long start = ReportDataStore.getExecutionStart();
        long end = ReportDataStore.getExecutionEnd();
        PdfPTable t = new PdfPTable(new float[]{1.3f, 3f});
        t.setWidthPercentage(100);
        keyValue(t, "Environment", config.getEnv());
        keyValue(t, "Browser", config.getBrowser() + (config.isHeadless() ? " (headless)" : "")
                + (config.isRemoteEnabled() ? " on Grid" : ""));
        keyValue(t, "OS", System.getProperty("os.name") + " " + System.getProperty("os.version"));
        keyValue(t, "Java version", System.getProperty("java.version"));
        keyValue(t, "Start time", TIME_FMT.format(Instant.ofEpochMilli(start)));
        keyValue(t, "End time", TIME_FMT.format(Instant.ofEpochMilli(end)));
        keyValue(t, "Total duration", formatDuration(end - start));
        doc.add(t);
    }

    // counts and pass percentage
    private static void addSummary(Document doc, List<TestRecord> records) {
        long passed = records.stream().filter(r -> "PASS".equals(r.getStatus())).count();
        long failed = records.stream().filter(r -> "FAIL".equals(r.getStatus())).count();
        long skipped = records.stream().filter(r -> "SKIP".equals(r.getStatus())).count();
        int total = records.size();
        double percent = total == 0 ? 0 : passed * 100.0 / total;

        doc.add(new Paragraph("Summary", H2));
        PdfPTable t = new PdfPTable(5);
        t.setWidthPercentage(100);
        t.setSpacingBefore(6);
        for (String h : new String[]{"Total", "Passed", "Failed", "Skipped", "Pass %"}) {
            t.addCell(headerCell(h));
        }
        t.addCell(cell(String.valueOf(total), BOLD, null));
        t.addCell(cell(String.valueOf(passed), WHITE_BOLD, GREEN));
        t.addCell(cell(String.valueOf(failed), WHITE_BOLD, failed > 0 ? RED : GREEN));
        t.addCell(cell(String.valueOf(skipped), WHITE_BOLD, skipped > 0 ? AMBER : GREEN));
        t.addCell(cell(String.format(Locale.ROOT, "%.1f%%", percent), BOLD, null));
        doc.add(t);
    }

    // one row per test case
    private static void addResultsTable(Document doc, List<TestRecord> records) {
        doc.add(new Paragraph("Test cases", H2));
        PdfPTable t = new PdfPTable(new float[]{0.4f, 4f, 2f, 1f, 1f, 0.8f});
        t.setWidthPercentage(100);
        t.setSpacingBefore(6);
        t.setHeaderRows(1);
        for (String h : new String[]{"#", "Test", "Class", "Status", "Duration", "Retries"}) {
            t.addCell(headerCell(h));
        }
        int i = 1;
        for (TestRecord r : records) {
            t.addCell(cell(String.valueOf(i++), NORMAL, null));
            t.addCell(cell(r.getName(), NORMAL, null));
            t.addCell(cell(r.getClassName(), NORMAL, null));
            t.addCell(cell(r.getStatus(), WHITE_BOLD, statusColor(r.getStatus())));
            t.addCell(cell(formatDuration(r.getDurationMs()), NORMAL, null));
            t.addCell(cell(String.valueOf(r.getRetryCount()), NORMAL, null));
        }
        doc.add(t);
    }

    // failure details and screenshots per test
    private static void addDetails(Document doc, List<TestRecord> records) {
        List<TestRecord> withDetails = records.stream()
                .filter(r -> r.getErrorMessage() != null || !r.getScreenshots().isEmpty()).toList();
        if (withDetails.isEmpty()) {
            return;
        }
        doc.newPage();
        doc.add(new Paragraph("Details", H2));
        for (TestRecord r : withDetails) {
            Paragraph title = new Paragraph();
            title.setSpacingBefore(10);
            title.add(new Chunk(r.getName() + "  ", BOLD));
            title.add(new Chunk(" " + r.getStatus() + " ", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL, statusColor(r.getStatus()))));
            doc.add(title);
            if (r.getErrorMessage() != null) {
                doc.add(new Paragraph("Error: " + r.getErrorMessage(), NORMAL));
                if (r.getStackTrace() != null) {
                    doc.add(new Paragraph(r.getStackTrace(), SMALL));
                }
            }
            for (TestRecord.Screenshot s : r.getScreenshots()) {
                addScreenshot(doc, s);
            }
        }
    }

    // adds one screenshot scaled to the page width
    private static void addScreenshot(Document doc, TestRecord.Screenshot s) {
        try {
            if (!new File(s.path()).exists()) {
                log.warn("Screenshot missing for PDF: {}", s.path());
                return;
            }
            doc.add(new Paragraph("[" + s.event() + "] " + s.label(), NORMAL));
            Image image = Image.getInstance(s.path());
            image.scaleToFit(doc.getPageSize().getWidth() - 72, 300);
            image.setAlignment(Element.ALIGN_CENTER);
            doc.add(image);
        } catch (Exception e) {
            log.warn("Could not add screenshot {} to PDF: {}", s.path(), e.getMessage());
        }
    }

    /**
     * Returns the first lines of a stack trace for the report.
     *
     * @param throwable exception
     * @return short stack trace text
     */
    public static String shortStackTrace(Throwable throwable) {
        if (throwable == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(throwable.toString());
        StackTraceElement[] elements = throwable.getStackTrace();
        for (int i = 0; i < Math.min(STACK_LINES, elements.length); i++) {
            sb.append("\n    at ").append(elements[i]);
        }
        return sb.toString();
    }

    // label/value row of the header table
    private static void keyValue(PdfPTable t, String key, String value) {
        t.addCell(cell(key, BOLD, new Color(235, 238, 242)));
        t.addCell(cell(value, NORMAL, null));
    }

    // dark header cell
    private static PdfPCell headerCell(String text) {
        return cell(text, WHITE_BOLD, HEADER_BG);
    }

    // table cell with optional background
    private static PdfPCell cell(String text, Font font, Color background) {
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, font));
        c.setPadding(4);
        if (background != null) {
            c.setBackgroundColor(background);
        }
        return c;
    }

    // colour for a status
    private static Color statusColor(String status) {
        return switch (status) {
            case "PASS" -> GREEN;
            case "FAIL" -> RED;
            default -> AMBER;
        };
    }

    // formats milliseconds as "1m 05s" or "3.2s"
    private static String formatDuration(long ms) {
        if (ms < 60_000) {
            return String.format(Locale.ROOT, "%.1fs", ms / 1000.0);
        }
        return String.format(Locale.ROOT, "%dm %02ds", ms / 60_000, (ms / 1000) % 60);
    }
}
