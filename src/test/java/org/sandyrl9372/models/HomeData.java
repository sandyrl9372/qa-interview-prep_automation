package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Expected content of the home screen ({@code home_data.json}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class HomeData extends TestDataRecord {

    private String pageTitle;
    private String heading;
    private String subtitle;
    private int cardsPerTopic;
    private List<String> topics;
    private long maxPageLoadMs = 3000;
    private String unknownPath;

    /** @return browser tab title */
    public String getPageTitle() {
        return pageTitle;
    }

    /** @param pageTitle browser tab title */
    public void setPageTitle(String pageTitle) {
        this.pageTitle = pageTitle;
    }

    /** @return main heading */
    public String getHeading() {
        return heading;
    }

    /** @param heading main heading */
    public void setHeading(String heading) {
        this.heading = heading;
    }

    /** @return subtitle under the heading */
    public String getSubtitle() {
        return subtitle;
    }

    /** @param subtitle subtitle under the heading */
    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    /** @return number of cards in each topic */
    public int getCardsPerTopic() {
        return cardsPerTopic;
    }

    /** @param cardsPerTopic number of cards in each topic */
    public void setCardsPerTopic(int cardsPerTopic) {
        this.cardsPerTopic = cardsPerTopic;
    }

    /** @return topic names in display order */
    public List<String> getTopics() {
        return topics;
    }

    /** @param topics topic names in display order */
    public void setTopics(List<String> topics) {
        this.topics = topics;
    }

    /** @return maximum time for the home page to show its topics, in milliseconds */
    public long getMaxPageLoadMs() {
        return maxPageLoadMs;
    }

    /** @param maxPageLoadMs maximum load time in milliseconds */
    public void setMaxPageLoadMs(long maxPageLoadMs) {
        this.maxPageLoadMs = maxPageLoadMs;
    }

    /** @return a path that does not exist in the app, e.g. {@code /abc-not-found} */
    public String getUnknownPath() {
        return unknownPath;
    }

    /** @param unknownPath a path that does not exist in the app */
    public void setUnknownPath(String unknownPath) {
        this.unknownPath = unknownPath;
    }
}
