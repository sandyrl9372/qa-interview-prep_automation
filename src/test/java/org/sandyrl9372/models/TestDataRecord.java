package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.sandyrl9372.constants.FrameworkConstants;

/**
 * Base class for JSON test data records: id, description and the {@code run} Y/N flag.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TestDataRecord {

    private String testCaseId;
    private String description;
    private String run = FrameworkConstants.RUN_YES;

    /** @return test case id, e.g. {@code TC_01} */
    public String getTestCaseId() {
        return testCaseId;
    }

    /** @param testCaseId test case id */
    public void setTestCaseId(String testCaseId) {
        this.testCaseId = testCaseId;
    }

    /** @return short description of the record */
    public String getDescription() {
        return description;
    }

    /** @param description short description */
    public void setDescription(String description) {
        this.description = description;
    }

    /** @return run flag, {@code Y} or {@code N} */
    public String getRun() {
        return run;
    }

    /** @param run run flag, {@code Y} or {@code N} */
    public void setRun(String run) {
        this.run = run;
    }

    /** @return true when {@code run} is {@code Y} (case-insensitive) */
    public boolean isRunnable() {
        return FrameworkConstants.RUN_YES.equalsIgnoreCase(run == null ? "" : run.trim());
    }

    /** @return label used in report test names, e.g. {@code TC_01 - Selenium topic} */
    public String label() {
        return testCaseId + (description == null ? "" : " - " + description);
    }

    @Override
    public String toString() {
        return label();
    }
}
