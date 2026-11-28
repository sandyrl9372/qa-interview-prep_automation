package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Every question and answer of one topic, in deck order ({@code questions_data.json}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class QuestionsData extends TestDataRecord {

    /**
     * One flashcard.
     *
     * @param question question text
     * @param answer   answer text
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Card(String question, String answer) {
    }

    private String topic;
    private List<Card> cards;

    /** @return topic name */
    public String getTopic() {
        return topic;
    }

    /** @param topic topic name */
    public void setTopic(String topic) {
        this.topic = topic;
    }

    /** @return cards in deck order */
    public List<Card> getCards() {
        return cards;
    }

    /** @param cards cards in deck order */
    public void setCards(List<Card> cards) {
        this.cards = cards;
    }
}
