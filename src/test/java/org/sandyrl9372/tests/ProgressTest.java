package org.sandyrl9372.tests;

import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.pages.FlashcardPage;
import org.sandyrl9372.pages.HomePage;
import org.sandyrl9372.pages.ResultsPage;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Marking cards, progress and persistence (progress is saved in localStorage and shown on the topic cards).
 * Covers TC_017, TC_018, TC_019, TC_022, TC_028, TC_030, TC_031, TC_032.
 */
public class ProgressTest extends BaseTest {

    @Test(description = "TC_017: Marking a card as known updates the known count and progress bar", groups = {"smoke", "progress"})
    public void verifyMarkKnownUpdatesProgress() {
        HomePage home = pages().homePage().waitUntilLoaded()
                .openTopic("Selenium").markCards(1, true).goBackToAllTopics();

        AssertionUtils.softAssertEquals(home.getTopicProgress("Selenium"), "1 / 7 known", "Known count after one known card");
        AssertionUtils.softAssertTrue(home.getProgressBarWidth("Selenium").startsWith("14.2"), "Progress bar is 1/7 (~14.29%)");
    }

    @Test(description = "TC_018: A card marked 'Need practice' is listed for review and not counted as known",
            groups = {"regression", "progress"})
    public void verifyMarkNeedPractice() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("Playwright");
        String firstQuestion = cards.getQuestion();

        cards.markCurrentCard(false);
        ResultsPage results = cards.answerDeck(6);
        AssertionUtils.softAssertEquals(results.getScoreText(), "6 / 7", "Score with one card for review");
        AssertionUtils.softAssertEquals(results.getMissedQuestions(), List.of(firstQuestion), "Review list has the marked card");
        AssertionUtils.softAssertEquals(results.getPracticeAgainText(), "Practice these 1 again", "Review count on the button");

        HomePage home = results.goToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("Playwright"), "6 / 7 known", "Review card not counted as known");
    }

    @Test(description = "TC_019: Changing a card's mark keeps only the latest mark (no double counting)",
            groups = {"regression", "progress"})
    public void verifyChangingMarkKeepsLatest() {
        // the app has no "go back to a card"; a card is re-marked by restarting the topic
        ResultsPage first = pages().homePage().waitUntilLoaded().openTopic("Cypress").answerDeck(7);
        AssertionUtils.assertEquals(first.getScoreText(), "7 / 7", "All cards marked known first");

        FlashcardPage restarted = first.restartTopic();
        restarted.markCurrentCard(false);           // card 1: known -> need practice
        HomePage home = restarted.goBackToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("Cypress"), "6 / 7 known", "Card 1 changed to need practice");

        home.openTopic("Cypress").markCards(1, true).goBackToAllTopics();   // card 1: need practice -> known
        AssertionUtils.softAssertEquals(home.getTopicProgress("Cypress"), "7 / 7 known", "Card 1 changed back to known, counted once");
    }

    @Test(description = "TC_022: Leaving a topic and reopening it keeps the progress and starts again from card 1",
            groups = {"regression", "progress"})
    public void verifyProgressKeptWhenReopeningTopic() {
        HomePage home = pages().homePage().waitUntilLoaded()
                .openTopic("Java").markCards(3, true).goBackToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("Java"), "3 / 7 known", "Progress after leaving the topic");

        FlashcardPage reopened = home.openTopic("Java");
        AssertionUtils.softAssertEquals(reopened.getCounterText(), "Card 1 of 7", "Reopened topic starts from card 1");
        home = reopened.goBackToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("Java"), "3 / 7 known", "Progress unchanged after reopening");
    }

    @Test(description = "TC_028: Progress increases after each card marked known and matches known / total",
            groups = {"regression", "progress"})
    public void verifyProgressUpdatesAfterEachMark() {
        // progress is shown on the topic card (home), so it is checked after each extra card
        HomePage home = pages().homePage().waitUntilLoaded();
        for (int known = 1; known <= 6; known++) {
            home = home.openTopic("JavaScript").markCards(known, true).goBackToAllTopics();
            AssertionUtils.softAssertEquals(home.getTopicProgress("JavaScript"), known + " / 7 known", "Known count after " + known + " card(s)");
            String expectedWidth = String.valueOf(known * 100.0 / 7).substring(0, 4);
            AssertionUtils.softAssertTrue(home.getProgressBarWidth("JavaScript").startsWith(expectedWidth),
                    "Progress bar after " + known + " card(s) starts with " + expectedWidth + "%");
        }
    }

    @Test(description = "TC_030: Cards left without a mark are not counted as known (score not inflated)",
            groups = {"regression", "progress"})
    public void verifyUnmarkedCardsNotCounted() {
        // the app cannot skip a card; leaving the topic early leaves the rest unmarked
        HomePage home = pages().homePage().waitUntilLoaded()
                .openTopic("TypeScript").markCards(2, true).goBackToAllTopics();

        AssertionUtils.assertEquals(home.getTopicProgress("TypeScript"), "2 / 7 known", "Only the 2 marked cards count");
    }

    @Test(description = "TC_031: Refreshing in the middle of a topic reloads without error and keeps saved progress",
            groups = {"regression", "progress"})
    public void verifyRefreshMidTopic() {
        pages().homePage().waitUntilLoaded().openTopic("TestNG").markCards(2, true);

        utils().refresh();
        HomePage home = pages().homePage().waitUntilLoaded();
        ScreenshotUtils.checkpoint("After refresh in the middle of a topic");
        AssertionUtils.softAssertEquals(home.getHeading(), "Tester Interview Prep", "Page reloads to the home screen (by design)");
        AssertionUtils.softAssertEquals(home.getTopicProgress("TestNG"), "2 / 7 known", "Marked cards kept after refresh");
    }

    @Test(description = "TC_032: Progress is separate per topic", groups = {"regression", "progress"})
    public void verifyProgressIsSeparatePerTopic() {
        HomePage home = pages().homePage().waitUntilLoaded()
                .openTopic("Maven").markCards(4, true).goBackToAllTopics();

        FlashcardPage other = home.openTopic("SQL");
        AssertionUtils.softAssertEquals(other.getCounterText(), "Card 1 of 7", "Topic B starts fresh");
        home = other.goBackToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("SQL"), "0 / 7 known", "Topic A marks not in topic B");
        AssertionUtils.softAssertEquals(home.getTopicProgress("Maven"), "4 / 7 known", "Topic A progress unchanged");
    }
}
