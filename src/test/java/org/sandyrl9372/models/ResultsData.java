package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One score scenario ({@code results_data.json}): how many cards to mark known and the expected results.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResultsData extends TestDataRecord {

    private String topic;
    private int knownCount;
    private String expectedScore;
    private int expectedPercent;
    private int expectedMissedCount;

    /** @return topic name */
    public String getTopic() {
        return topic;
    }

    /** @param topic topic name */
    public void setTopic(String topic) {
        this.topic = topic;
    }

    /** @return number of cards to mark "I know this" */
    public int getKnownCount() {
        return knownCount;
    }

    /** @param knownCount number of cards to mark "I know this" */
    public void setKnownCount(int knownCount) {
        this.knownCount = knownCount;
    }

    /** @return expected score text, e.g. {@code 5 / 7} */
    public String getExpectedScore() {
        return expectedScore;
    }

    /** @param expectedScore expected score text */
    public void setExpectedScore(String expectedScore) {
        this.expectedScore = expectedScore;
    }

    /** @return expected rounded percentage */
    public int getExpectedPercent() {
        return expectedPercent;
    }

    /** @param expectedPercent expected rounded percentage */
    public void setExpectedPercent(int expectedPercent) {
        this.expectedPercent = expectedPercent;
    }

    /** @return expected number of "Need practice" cards */
    public int getExpectedMissedCount() {
        return expectedMissedCount;
    }

    /** @param expectedMissedCount expected number of "Need practice" cards */
    public void setExpectedMissedCount(int expectedMissedCount) {
        this.expectedMissedCount = expectedMissedCount;
    }
}
