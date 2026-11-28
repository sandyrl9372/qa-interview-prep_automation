package org.sandyrl9372.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.sandyrl9372.exceptions.FrameworkException;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Home screen: topic cards with "X / 7 known" progress and the Reset progress link.
 */
public class HomePage extends BasePage {

    private static final Logger log = LogManager.getLogger(HomePage.class);
    private static final Pattern PROGRESS = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");

    private static final By TOPIC_CARDS = By.cssSelector("button.topic");
    private static final By TOPIC_NAMES = By.cssSelector("button.topic .topic-name");
    private static final By TOPIC_META = By.cssSelector("button.topic .topic-meta");
    private static final By RESET_BUTTON = By.xpath("//main//button[contains(@class,'link-button') and not(ancestor::div[@class='topbar'])]");

    @FindBy(css = "main h1")
    private WebElement heading;

    @FindBy(css = "main p.subtitle")
    private WebElement subtitle;

    /**
     * @param driver driver of the current thread
     */
    public HomePage(WebDriver driver) {
        super(driver);
    }

    // XPath of one topic card, matched by its exact name
    private static String topicCardXpath(String topic) {
        return "//button[contains(@class,'topic')][.//span[@class='topic-name' and normalize-space()=" + xpathLiteral(topic) + "]]";
    }

    // safe XPath string literal
    private static String xpathLiteral(String s) {
        return s.contains("'") ? "\"" + s + "\"" : "'" + s + "'";
    }

    /**
     * Waits until the topic grid is shown.
     *
     * @return this page
     * @throws FrameworkException if the page does not load
     */
    public HomePage waitUntilLoaded() {
        utils.waitForVisible(TOPIC_CARDS, "Topic cards");
        return this;
    }

    /** @return main heading text */
    public String getHeading() {
        return utils.getText(heading, "Home heading");
    }

    /** @return subtitle text under the heading */
    public String getSubtitle() {
        return utils.getText(subtitle, "Home subtitle");
    }

    /** @return names of all topics in display order */
    public List<String> getTopicNames() {
        return utils.getTexts(TOPIC_NAMES, "Topic names");
    }

    /** @return number of topic cards */
    public int getTopicCount() {
        return utils.getElementCount(TOPIC_CARDS, "Topic cards");
    }

    /** @return progress text of every topic, e.g. {@code 0 / 7 known} */
    public List<String> getAllTopicProgress() {
        return utils.getTexts(TOPIC_META, "Topic progress labels");
    }

    /**
     * @param topic topic name, e.g. {@code Selenium}
     * @return progress text, e.g. {@code 3 / 7 known}
     */
    public String getTopicProgress(String topic) {
        return utils.getText(By.xpath(topicCardXpath(topic) + "//span[@class='topic-meta']"), topic + " progress");
    }

    /**
     * @param topic topic name
     * @return number of cards marked as known
     */
    public int getKnownCount(String topic) {
        return parseProgress(getTopicProgress(topic), 1);
    }

    /**
     * @param topic topic name
     * @return total number of cards in the topic
     */
    public int getTotalCount(String topic) {
        return parseProgress(getTopicProgress(topic), 2);
    }

    /**
     * @param topic topic name
     * @return width of the progress bar fill, e.g. {@code 42.857%}
     */
    public String getProgressBarWidth(String topic) {
        String style = utils.getAttribute(By.xpath(topicCardXpath(topic) + "//span[@class='bar-fill']"), "style", topic + " progress bar");
        Matcher m = Pattern.compile("width:\\s*([^;]+)").matcher(style == null ? "" : style);
        return m.find() ? m.group(1).trim() : "";
    }

    /**
     * Opens a topic's flashcards.
     *
     * @param topic topic name
     * @return flashcard page
     * @throws FrameworkException if the topic is not found
     */
    public FlashcardPage openTopic(String topic) {
        log.info("Opening topic '{}'", topic);
        utils.click(By.xpath(topicCardXpath(topic)), topic + " topic card");
        return new FlashcardPage(driver).waitUntilLoaded();
    }

    /** @return text of the reset link ({@code Reset progress} or the confirm text) */
    public String getResetButtonText() {
        return utils.getText(RESET_BUTTON, "Reset progress button");
    }

    /**
     * Clicks the reset link once (first click asks for confirmation).
     *
     * @return this page
     */
    public HomePage clickResetProgress() {
        utils.click(RESET_BUTTON, "Reset progress button");
        return this;
    }

    /**
     * Resets all progress (clicks the link twice to confirm).
     *
     * @return this page
     */
    public HomePage resetProgress() {
        clickResetProgress();
        utils.waitForText(RESET_BUTTON, "Click again", "Reset confirm button");
        clickResetProgress();
        utils.waitForText(RESET_BUTTON, "Reset progress", "Reset progress button");
        return this;
    }

    // reads group 1 (known) or 2 (total) from "X / Y known"
    private static int parseProgress(String text, int group) {
        Matcher m = PROGRESS.matcher(text);
        if (!m.find()) {
            throw new FrameworkException("Unexpected progress text: '" + text + "'");
        }
        return Integer.parseInt(m.group(group));
    }
}
