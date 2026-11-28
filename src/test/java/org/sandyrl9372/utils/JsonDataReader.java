package org.sandyrl9372.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.exceptions.FrameworkException;
import org.sandyrl9372.models.TestDataRecord;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

/**
 * Reads JSON test data files (from {@code testdata.dir}) into Maps or POJOs.
 */
public final class JsonDataReader {

    private static final Logger log = LogManager.getLogger(JsonDataReader.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private JsonDataReader() {
    }

    /**
     * Reads a JSON array file into a list of maps.
     * <p>Example: {@code JsonDataReader.readAsMaps("results_data.json")}</p>
     *
     * @param fileName file name inside {@code testdata.dir}
     * @return one map per JSON object
     * @throws FrameworkException if the file is missing or not valid JSON
     */
    public static List<Map<String, Object>> readAsMaps(String fileName) {
        return read(fileName, MAPPER.getTypeFactory().constructType(new TypeReference<List<Map<String, Object>>>() { }));
    }

    /**
     * Reads a JSON array file into a list of POJOs.
     * <p>Example: {@code JsonDataReader.readAsList("results_data.json", ResultsData.class)}</p>
     *
     * @param fileName file name inside {@code testdata.dir}
     * @param type     POJO class
     * @param <T>      POJO type
     * @return list of records
     * @throws FrameworkException if the file is missing or not valid JSON
     */
    public static <T> List<T> readAsList(String fileName, Class<T> type) {
        return read(fileName, MAPPER.getTypeFactory().constructCollectionType(List.class, type));
    }

    /**
     * Reads a whole JSON file into one object (POJO or Map).
     *
     * @param fileName file name inside {@code testdata.dir}
     * @param type     target class
     * @param <T>      target type
     * @return parsed object
     * @throws FrameworkException if the file is missing or not valid JSON
     */
    public static <T> T readAsObject(String fileName, Class<T> type) {
        return read(fileName, MAPPER.getTypeFactory().constructType(type));
    }

    /**
     * Reads a JSON array of records and keeps only those with {@code "run": "Y"}.
     * <p>Example: {@code JsonDataReader.readRunnable("flashcard_data.json", FlashcardData.class)}</p>
     *
     * @param fileName file name inside {@code testdata.dir}
     * @param type     record class extending {@link TestDataRecord}
     * @param <T>      record type
     * @return runnable records only
     * @throws FrameworkException if the file is missing or not valid JSON
     */
    public static <T extends TestDataRecord> List<T> readRunnable(String fileName, Class<T> type) {
        List<T> records = readAsList(fileName, type);
        List<T> runnable = records.stream().filter(r -> {
            if (!r.isRunnable()) {
                log.warn("Skipping test data '{}' from {} (run={})", r.label(), fileName, r.getRun());
                return false;
            }
            return true;
        }).toList();
        log.debug("{}: {} of {} records will run", fileName, runnable.size(), records.size());
        return runnable;
    }

    /**
     * Reads a JSON array as maps and keeps only rows with {@code "run": "Y"}.
     *
     * @param fileName file name inside {@code testdata.dir}
     * @return runnable rows only
     * @throws FrameworkException if the file is missing or not valid JSON
     */
    public static List<Map<String, Object>> readRunnableMaps(String fileName) {
        return readAsMaps(fileName).stream().filter(row -> {
            Object run = row.getOrDefault("run", FrameworkConstants.RUN_YES);
            if (!FrameworkConstants.RUN_YES.equalsIgnoreCase(String.valueOf(run).trim())) {
                log.warn("Skipping test data row {} from {} (run={})", row.get("testCaseId"), fileName, run);
                return false;
            }
            return true;
        }).toList();
    }

    /**
     * Wraps each record into a DataProvider row ({@code Object[][]} with one object per row).
     *
     * @param records data records
     * @return DataProvider rows
     */
    public static Object[][] toDataProvider(List<?> records) {
        Object[][] rows = new Object[records.size()][1];
        for (int i = 0; i < records.size(); i++) {
            rows[i][0] = records.get(i);
            log.debug("DataProvider row {}: {}", i + 1, records.get(i));
        }
        return rows;
    }

    // parses the file into the requested Jackson type
    private static <T> T read(String fileName, JavaType type) {
        log.debug("Reading JSON file {}", fileName);
        try (InputStream in = open(fileName)) {
            return MAPPER.readValue(in, type);
        } catch (IOException e) {
            log.error("Unable to parse JSON file {}", fileName, e);
            throw new FrameworkException("Unable to parse JSON file " + fileName + ": " + e.getMessage(), e);
        }
    }

    // opens the file from testdata.dir, falling back to the classpath folder testdata/
    private static InputStream open(String fileName) throws IOException {
        Path path = Paths.get(ConfigManager.getInstance().getTestDataDir(), fileName);
        if (!path.isAbsolute()) {
            path = Paths.get(FrameworkConstants.PROJECT_DIR).resolve(path);
        }
        if (Files.exists(path)) {
            log.debug("JSON path: {}", path);
            return Files.newInputStream(path);
        }
        InputStream in = JsonDataReader.class.getClassLoader().getResourceAsStream("testdata/" + fileName);
        if (in == null) {
            log.error("Test data file not found: {}", path);
            throw new FrameworkException("Test data file not found: " + path);
        }
        return in;
    }
}
