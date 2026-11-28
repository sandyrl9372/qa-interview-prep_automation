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
 * Results screen shown after the last card: score, percentage, missed cards and next actions.
 */
public class ResultsPage extends BasePage {

    private static final Logger log = LogManager.getLogger(ResultsPage.class);

    private static final By RESULTS = By.cssSelector("div.results");
    private static final By MISSED_ITEMS = By.cssSelector(".results .missed li");
    private static final By PRACTICE_AGAIN = By.xpath("//div[@class='results']//button[starts-with(normalize-space(),'Practice these')]");
    private static final By RESTART_TOPIC = By.xpath("//div[@class='results']//button[normalize-space()='Restart topic']");
    private static final By ALL_TOPICS = By.xpath("//div[@class='results']//button[normalize-space()='All topics']");

    @FindBy(css = ".results h1")
    private WebElement heading;

    @FindBy(css = ".results p.score")
    private WebElement score;

    @FindBy(css = ".results p.subtitle")
    private WebElement summary;

    /**
     * @param driver driver of the current thread
     */
    public ResultsPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the results are shown.
     *
     * @return this page
     */
    public ResultsPage waitUntilLoaded() {
        utils.waitForVisible(RESULTS, "Results panel");
        return this;
    }

    /** @return heading, e.g. {@code Selenium: done!} */
    public String getHeading() {
        return utils.getText(heading, "Results heading");
    }

    /** @return score text, e.g. {@code 5 / 7} */
    public String getScoreText() {
        return utils.getText(score, "Score");
    }

    /** @return summary text, e.g. {@code You knew 71% of these cards.} */
    public String getSummaryText() {
        return utils.getText(summary, "Score summary");
    }

    /** @return percentage from the summary text */
    public int getPercentage() {
        String text = getSummaryText();
        Matcher m = Pattern.compile("(\\d+)%").matcher(text);
        if (!m.find()) {
            throw new FrameworkException("No percentage in '" + text + "'");
        }
        return Integer.parseInt(m.group(1));
    }

    /** @return questions listed under "Need practice" (empty when none) */
    public List<String> getMissedQuestions() {
        if (utils.getElementCount(MISSED_ITEMS, "Missed questions") == 0) {
            return List.of();
        }
        return utils.getTexts(MISSED_ITEMS, "Missed questions");
    }

    /** @return true when the "Practice these N again" button is shown */
    public boolean isPracticeAgainDisplayed() {
        return utils.isDisplayed(PRACTICE_AGAIN, "Practice again button");
    }

    /** @return text of the practice-again button, e.g. {@code Practice these 2 again} */
    public String getPracticeAgainText() {
        return utils.getText(PRACTICE_AGAIN, "Practice again button");
    }

    /**
     * Starts a new round with only the missed cards.
     *
     * @return flashcard page
     */
    public FlashcardPage practiceMissedAgain() {
        log.info("Practising missed cards again");
        utils.click(PRACTICE_AGAIN, "Practice again button");
        return new FlashcardPage(driver).waitUntilLoaded();
    }

    /**
     * Restarts the whole topic.
     *
     * @return flashcard page
     */
    public FlashcardPage restartTopic() {
        utils.click(RESTART_TOPIC, "Restart topic button");
        return new FlashcardPage(driver).waitUntilLoaded();
    }

    /**
     * Returns to the home screen.
     *
     * @return home page
     */
    public HomePage goToAllTopics() {
        utils.click(ALL_TOPICS, "All topics button");
        return new HomePage(driver).waitUntilLoaded();
    }
}
