package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One topic's expected flashcard data ({@code flashcard_data.json}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlashcardData extends TestDataRecord {

    private String topic;
    private int totalCards;
    private String firstQuestion;
    private String firstAnswerStartsWith;

    /** @return topic name */
    public String getTopic() {
        return topic;
    }

    /** @param topic topic name */
    public void setTopic(String topic) {
        this.topic = topic;
    }

    /** @return number of cards in the topic */
    public int getTotalCards() {
        return totalCards;
    }

    /** @param totalCards number of cards in the topic */
    public void setTotalCards(int totalCards) {
        this.totalCards = totalCards;
    }

    /** @return question of card 1 */
    public String getFirstQuestion() {
        return firstQuestion;
    }

    /** @param firstQuestion question of card 1 */
    public void setFirstQuestion(String firstQuestion) {
        this.firstQuestion = firstQuestion;
    }

    /** @return start of the answer of card 1 */
    public String getFirstAnswerStartsWith() {
        return firstAnswerStartsWith;
    }

    /** @param firstAnswerStartsWith start of the answer of card 1 */
    public void setFirstAnswerStartsWith(String firstAnswerStartsWith) {
        this.firstAnswerStartsWith = firstAnswerStartsWith;
    }
}
