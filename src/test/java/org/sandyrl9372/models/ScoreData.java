package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One score-percentage scenario ({@code score_data.json}).
 * When {@code firstRoundKnown >= 0}, the full deck is answered first and the score is read
 * from the "Practice these N again" round, which allows deck sizes other than 7 (e.g. 2 of 4 = 50%).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ScoreData extends TestDataRecord {

    private String topic;
    private int firstRoundKnown = -1;
    private int knownCount;
    private String expectedScore;
    private int expectedPercent;

    /** @return topic name */
    public String getTopic() {
        return topic;
    }

    /** @param topic topic name */
    public void setTopic(String topic) {
        this.topic = topic;
    }

    /** @return cards marked known in the first full round, or -1 to score the full deck */
    public int getFirstRoundKnown() {
        return firstRoundKnown;
    }

    /** @param firstRoundKnown cards marked known in the first full round, or -1 */
    public void setFirstRoundKnown(int firstRoundKnown) {
        this.firstRoundKnown = firstRoundKnown;
    }

    /** @return cards marked known in the scored round */
    public int getKnownCount() {
        return knownCount;
    }

    /** @param knownCount cards marked known in the scored round */
    public void setKnownCount(int knownCount) {
        this.knownCount = knownCount;
    }

    /** @return expected score text, e.g. {@code 2 / 4} */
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
}
