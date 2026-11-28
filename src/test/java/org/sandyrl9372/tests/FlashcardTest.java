package org.sandyrl9372.tests;

import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.dataproviders.TestDataProviders;
import org.sandyrl9372.models.FlashcardData;
import org.sandyrl9372.models.QuestionsData;
import org.sandyrl9372.pages.FlashcardPage;
import org.sandyrl9372.pages.HomePage;
import org.sandyrl9372.pages.ResultsPage;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Topic, flashcard counter, flip card and back to All Topics.
 * Covers TC_003, TC_005-TC_008, TC_011-TC_016, TC_021, TC_034.
 * The app has no Next/Previous buttons: marking a card moves to the next one.
 */
public class FlashcardTest extends BaseTest {

    @Test(dataProvider = "flashcardData", dataProviderClass = TestDataProviders.class,
            description = "TC_005, TC_006, TC_007: Each topic opens with its name, card 1 of N and its first question, then returns home",
            groups = {"smoke", "flashcard"})
    public void verifyTopicOpensOnFirstCard(FlashcardData data) {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic(data.getTopic());

        AssertionUtils.softAssertEquals(cards.getTopicTitle(), data.getTopic(), "Top bar topic title");
        AssertionUtils.softAssertEquals(cards.getCounterText(), "Card 1 of " + data.getTotalCards(), "Card counter");
        AssertionUtils.softAssertEquals(cards.getQuestion(), data.getFirstQuestion(), "First question");
        AssertionUtils.softAssertFalse(cards.isFlipped(), "Card starts on the question side");
        AssertionUtils.softAssertEquals(cards.getCardAriaLabel(), "Show answer", "Card aria-label");
        AssertionUtils.softAssertEquals(cards.getCardHint(), "Click to see the answer", "Card hint");
        AssertionUtils.softAssertTrue(cards.isHintDisplayed(), "'Try to answer' hint shown before flipping");
        AssertionUtils.softAssertFalse(cards.areAnswerButtonsDisplayed(), "Answer buttons hidden before flipping");

        HomePage home = cards.goBackToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicCount(), 12, "Back on All Topics");
    }

    @Test(dataProvider = "flashcardData", dataProviderClass = TestDataProviders.class,
            description = "TC_003: Card count on the topic matches the flashcard counter total", groups = {"regression", "flashcard"})
    public void verifyTopicCardCountMatchesCounter(FlashcardData data) {
        HomePage home = pages().homePage().waitUntilLoaded();
        int countOnHome = home.getTotalCount(data.getTopic());

        FlashcardPage cards = home.openTopic(data.getTopic());
        AssertionUtils.softAssertEquals(cards.getTotalCards(), countOnHome, "Counter total matches the count on the topic card");
        AssertionUtils.softAssertEquals(countOnHome, data.getTotalCards(), "Card count matches test data");
    }

    @Test(dataProvider = "flashcardData", dataProviderClass = TestDataProviders.class,
            description = "TC_012, TC_013: Flipping shows the answer and answer buttons; flipping again shows the same question",
            groups = {"smoke", "flashcard"})
    public void verifyFlipCardShowsAnswer(FlashcardData data) {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic(data.getTopic());
        String question = cards.getQuestion();

        cards.flipCard();
        ScreenshotUtils.checkpoint(data.getTopic() + " card flipped");
        AssertionUtils.softAssertTrue(cards.isFlipped(), "Card flipped to the answer side");
        AssertionUtils.softAssertEquals(cards.getCardAriaLabel(), "Show question", "Card aria-label after flip");
        AssertionUtils.softAssertTrue(cards.getAnswer().startsWith(data.getFirstAnswerStartsWith()), "Answer text of card 1");
        AssertionUtils.softAssertTrue(cards.areAnswerButtonsDisplayed(), "Need practice / I know this buttons shown");
        AssertionUtils.softAssertFalse(cards.isHintDisplayed(), "'Try to answer' hint hidden after flip");

        cards.flipCard();
        AssertionUtils.softAssertFalse(cards.isFlipped(), "Card flipped back to the question side");
        AssertionUtils.softAssertEquals(cards.getCardAriaLabel(), "Show answer", "Card aria-label after second flip");
        AssertionUtils.softAssertEquals(cards.getQuestion(), question, "Same question after flipping back");
    }

    @Test(description = "TC_014: Flipping the same card 5 times switches sides every time", groups = {"regression", "flashcard"})
    public void verifyFlipManyTimes() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("Java");
        String question = cards.getQuestion();

        for (int i = 1; i <= 5; i++) {
            cards.flipCard();
            boolean expectFlipped = i % 2 == 1;
            AssertionUtils.softAssertEquals(cards.isFlipped(), expectFlipped, "Flip " + i + " shows the " + (expectFlipped ? "answer" : "question"));
        }
        AssertionUtils.softAssertEquals(cards.getCounterText(), "Card 1 of 7", "Still on card 1");
        AssertionUtils.softAssertEquals(cards.getQuestion(), question, "Same card after flipping");
    }

    @Test(description = "TC_008, TC_015: Marking a card moves to the next card, which opens on the question side",
            groups = {"smoke", "flashcard"})
    public void verifyMarkingCardMovesToNext() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("Selenium");
        String firstQuestion = cards.getQuestion();

        cards.flipCard().markKnown();
        AssertionUtils.assertEquals(cards.getCounterText(), "Card 2 of 7", "Counter after I know this");
        AssertionUtils.softAssertTrue(!cards.getQuestion().equals(firstQuestion), "A new question is shown");
        AssertionUtils.softAssertFalse(cards.isFlipped(), "New card starts on the question side");
        AssertionUtils.softAssertEquals(cards.getCardAriaLabel(), "Show answer", "New card shows its question, not its answer");

        cards.flipCard().markNeedPractice();
        AssertionUtils.assertEquals(cards.getCounterText(), "Card 3 of 7", "Counter after Need practice");
    }

    @Test(description = "TC_011: After the last card the Results screen shows and the counter never goes above N",
            groups = {"regression", "flashcard"})
    public void verifyLastCardGoesToResults() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("Cucumber");
        int total = cards.getTotalCards();

        for (int i = 1; i < total; i++) {
            AssertionUtils.softAssertEquals(cards.getCurrentCardNumber(), i, "Counter on step " + i);
            cards.markCurrentCard(true);
        }
        AssertionUtils.assertEquals(cards.getCounterText(), "Card " + total + " of " + total, "Last card counter");
        cards.markCurrentCard(true);

        ResultsPage results = pages().resultsPage().waitUntilLoaded();
        AssertionUtils.softAssertEquals(results.getHeading(), "Cucumber: done!", "Results shown after the last card");
        AssertionUtils.softAssertEquals(utils().getElementCount(org.openqa.selenium.By.cssSelector("p.counter"), "Card counter"), 0,
                "No counter beyond the last card");
    }

    @Test(dataProvider = "questionsData", dataProviderClass = TestDataProviders.class,
            description = "TC_016: Every question and answer of the topic matches the test data", groups = {"regression", "flashcard"})
    public void verifyQuestionsAndAnswersMatchData(QuestionsData data) {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic(data.getTopic());
        List<QuestionsData.Card> expected = data.getCards();
        AssertionUtils.assertEquals(cards.getTotalCards(), expected.size(), "Number of cards in " + data.getTopic());

        for (int i = 0; i < expected.size(); i++) {
            QuestionsData.Card card = expected.get(i);
            AssertionUtils.softAssertEquals(cards.getQuestion(), card.question(), "Question of card " + (i + 1));
            cards.flipCard();
            AssertionUtils.softAssertEquals(cards.getAnswer(), card.answer(), "Answer of card " + (i + 1));
            cards.markCurrentCard(true);
        }
    }

    @Test(description = "TC_034: Fast repeated clicks keep the card state and counter correct", groups = {"regression", "flashcard"})
    public void verifyFastRepeatedClicks() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("API Testing");

        cards.clickCardRapidly(9);
        AssertionUtils.softAssertTrue(cards.isFlipped(), "Odd number of fast clicks leaves the card flipped");
        AssertionUtils.softAssertEquals(cards.getCounterText(), "Card 1 of 7", "Fast flips do not change the card");

        cards.clickKnownTwiceRapidly();
        AssertionUtils.softAssertEquals(cards.getCounterText(), "Card 2 of 7", "Double click on I know this moves only one card");
        AssertionUtils.softAssertFalse(cards.isFlipped(), "Next card is on the question side");

        HomePage home = cards.goBackToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("API Testing"), "1 / 7 known", "Only one card counted as known");
    }

    @Test(description = "TC_021: 'All topics' returns to the home screen with the full topic list", groups = {"smoke", "flashcard"})
    public void verifyBackToAllTopics() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("Cucumber");
        cards.flipCard().markKnown();

        HomePage home = cards.goBackToAllTopics();
        AssertionUtils.assertEquals(home.getHeading(), "Tester Interview Prep", "Home heading after going back");
        AssertionUtils.softAssertEquals(home.getTopicCount(), 12, "All topic cards shown again");
        AssertionUtils.softAssertEquals(home.getTopicProgress("Cucumber"), "1 / 7 known", "Answered card is saved");
    }
}
