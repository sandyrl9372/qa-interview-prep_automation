package org.sandyrl9372.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.sandyrl9372.exceptions.FrameworkException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Flashcard screen: "Card N of M" counter, flip card, Need practice / I know this, back to all topics.
 */
public class FlashcardPage extends BasePage {

    private static final Logger log = LogManager.getLogger(FlashcardPage.class);
    private static final Pattern COUNTER = Pattern.compile("Card\\s+(\\d+)\\s+of\\s+(\\d+)");

    private static final By COUNTER_TEXT = By.cssSelector("p.counter");
    private static final By CARD = By.cssSelector("button.card");
    private static final By HINT = By.cssSelector("p.hint");
    private static final By NEED_PRACTICE = By.cssSelector("button.btn.practice");
    private static final By I_KNOW_THIS = By.cssSelector("button.btn.known");

    @FindBy(css = ".topbar-title")
    private WebElement topicTitle;

    @FindBy(css = ".topbar .link-button")
    private WebElement allTopicsLink;

    @FindBy(css = ".card-front .card-text")
    private WebElement questionText;

    @FindBy(css = ".card-back .card-text")
    private WebElement answerText;

    @FindBy(css = ".card-front .card-hint")
    private WebElement cardHint;

    private final List<String> practiceQuestions = new ArrayList<>();

    /**
     * @param driver driver of the current thread
     */
    public FlashcardPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the card counter is shown.
     *
     * @return this page
     */
    public FlashcardPage waitUntilLoaded() {
        utils.waitForVisible(COUNTER_TEXT, "Card counter");
        return this;
    }

    /** @return topic name in the top bar */
    public String getTopicTitle() {
        return utils.getText(topicTitle, "Topic title");
    }

    /** @return counter text, e.g. {@code Card 1 of 7} */
    public String getCounterText() {
        return utils.getText(COUNTER_TEXT, "Card counter");
    }

    /** @return current card number (1-based) */
    public int getCurrentCardNumber() {
        return parseCounter(1);
    }

    /** @return total cards in this deck */
    public int getTotalCards() {
        return parseCounter(2);
    }

    /** @return question of the current card */
    public String getQuestion() {
        return utils.getProperty(questionText, "textContent", "Question text");
    }

    /** @return answer of the current card (read from the DOM, even before flipping) */
    public String getAnswer() {
        return utils.getProperty(answerText, "textContent", "Answer text");
    }

    /** @return hint on the card front, e.g. {@code Click to see the answer} */
    public String getCardHint() {
        return utils.getProperty(cardHint, "textContent", "Card hint");
    }

    /** @return aria-label of the card ({@code Show answer} / {@code Show question}) */
    public String getCardAriaLabel() {
        return utils.getAttribute(CARD, "aria-label", "Flashcard");
    }

    /** @return true when the card shows its answer side */
    public boolean isFlipped() {
        String cls = utils.getAttribute(CARD, "class", "Flashcard");
        return cls != null && cls.contains("flipped");
    }

    /**
     * Clicks the card to flip it and waits for the flip.
     *
     * @return this page
     */
    public FlashcardPage flipCard() {
        boolean wasFlipped = isFlipped();
        utils.click(CARD, "Flashcard");
        utils.waitForAttributeContains(CARD, "aria-label", wasFlipped ? "Show answer" : "Show question", "Flashcard");
        return this;
    }

    /** @return true when the "try to answer" hint is shown under the card */
    public boolean isHintDisplayed() {
        return utils.isDisplayed(HINT, "Answer hint");
    }

    /** @return hint text under the card */
    public String getHintText() {
        return utils.getText(HINT, "Answer hint");
    }

    /** @return true when Need practice and I know this buttons are shown */
    public boolean areAnswerButtonsDisplayed() {
        return utils.isDisplayed(NEED_PRACTICE, "Need practice button") && utils.isDisplayed(I_KNOW_THIS, "I know this button");
    }

    /**
     * Marks the current (flipped) card as known.
     *
     * @return this page
     */
    public FlashcardPage markKnown() {
        utils.click(I_KNOW_THIS, "I know this button");
        return this;
    }

    /**
     * Marks the current (flipped) card as needing practice.
     *
     * @return this page
     */
    public FlashcardPage markNeedPractice() {
        utils.click(NEED_PRACTICE, "Need practice button");
        return this;
    }

    /**
     * Returns to the home screen.
     *
     * @return home page
     */
    public HomePage goBackToAllTopics() {
        utils.click(allTopicsLink, "All topics link");
        return new HomePage(driver).waitUntilLoaded();
    }

    /**
     * Clicks the card many times in a row from JavaScript, with no waits in between (stress check).
     *
     * @param times number of clicks
     * @return this page
     */
    public FlashcardPage clickCardRapidly(int times) {
        utils.executeScript("const c=document.querySelector('button.card');for(let i=0;i<arguments[0];i++){c.click();}", times);
        log.info("Clicked the card {} times rapidly", times);
        return this;
    }

    /**
     * Clicks "I know this" twice in the same instant (double submit check). The card must be flipped.
     *
     * @return this page
     */
    public FlashcardPage clickKnownTwiceRapidly() {
        utils.waitForVisible(I_KNOW_THIS, "I know this button");
        utils.executeScript("const b=document.querySelector('button.btn.known');b.click();b.click();");
        log.info("Clicked I know this twice rapidly");
        return this;
    }

    /**
     * Flips the current card (if needed), marks it and waits for the next card or the results screen.
     *
     * @param known true for "I know this", false for "Need practice"
     * @return this page
     */
    public FlashcardPage markCurrentCard(boolean known) {
        int current = getCurrentCardNumber();
        int total = getTotalCards();
        if (!isFlipped()) {
            flipCard();
        }
        if (known) {
            markKnown();
        } else {
            practiceQuestions.add(getQuestion());
            markNeedPractice();
        }
        if (current < total) {
            utils.waitForText(COUNTER_TEXT, "Card " + (current + 1) + " of " + total, "Card counter");
        } else {
            utils.waitForVisible(By.cssSelector("div.results"), "Results panel");
        }
        return this;
    }

    /**
     * Marks the next {@code count} cards and stays on the flashcard screen.
     * <p>Example: {@code flashcards.markCards(2, true)} marks cards 1 and 2 as known.</p>
     *
     * @param count number of cards to mark (must leave at least one card)
     * @param known true for "I know this", false for "Need practice"
     * @return this page
     * @throws FrameworkException if count would finish the deck
     */
    public FlashcardPage markCards(int count, boolean known) {
        int remaining = getTotalCards() - getCurrentCardNumber() + 1;
        if (count < 0 || count >= remaining) {
            throw new FrameworkException("count " + count + " must be between 0 and " + (remaining - 1) + "; use answerDeck to finish");
        }
        log.info("Marking {} card(s) as {}", count, known ? "known" : "need practice");
        for (int i = 0; i < count; i++) {
            markCurrentCard(known);
        }
        return this;
    }

    /**
     * Answers every remaining card: the first {@code knownCount} as known, the rest as need practice.
     * <p>Example: {@code flashcards.answerDeck(5)} on a fresh 7-card deck gives a 5 / 7 score.</p>
     *
     * @param knownCount number of remaining cards to mark as known
     * @return results page
     * @throws FrameworkException if knownCount is larger than the remaining cards
     */
    public ResultsPage answerDeck(int knownCount) {
        int remaining = getTotalCards() - getCurrentCardNumber() + 1;
        if (knownCount < 0 || knownCount > remaining) {
            throw new FrameworkException("knownCount " + knownCount + " must be between 0 and " + remaining);
        }
        log.info("Answering {} cards: {} known, {} need practice", remaining, knownCount, remaining - knownCount);
        practiceQuestions.clear();
        for (int i = 1; i <= remaining; i++) {
            markCurrentCard(i <= knownCount);
        }
        return new ResultsPage(driver).waitUntilLoaded();
    }

    /** @return questions marked "Need practice" since the last {@link #answerDeck(int)} started */
    public List<String> getQuestionsMarkedForPractice() {
        return List.copyOf(practiceQuestions);
    }

    // reads group 1 (current) or 2 (total) from "Card N of M"
    private int parseCounter(int group) {
        String text = getCounterText();
        Matcher m = COUNTER.matcher(text);
        if (!m.find()) {
            throw new FrameworkException("Unexpected card counter text: '" + text + "'");
        }
        return Integer.parseInt(m.group(group));
    }
}
