package org.sandyrl9372.tests;

import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.dataproviders.TestDataProviders;
import org.sandyrl9372.models.ResultsData;
import org.sandyrl9372.models.ScoreData;
import org.sandyrl9372.pages.FlashcardPage;
import org.sandyrl9372.pages.HomePage;
import org.sandyrl9372.pages.ResultsPage;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.sandyrl9372.utils.WebDriverUtils;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Results screen: score and percentage (data-driven), missed cards, practice again, restart and saved progress.
 * Covers TC_024, TC_025, TC_026, TC_027, TC_029.
 */
public class ResultsTest extends BaseTest {

    @Test(dataProvider = "resultsData", dataProviderClass = TestDataProviders.class,
            description = "TC_024, TC_025: Results screen after the last card shows score and missed cards matching the answers given", groups = {"smoke", "results"})
    public void verifyScoreAfterAnsweringDeck(ResultsData data) {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic(data.getTopic());
        ResultsPage results = cards.answerDeck(data.getKnownCount());
        List<String> practiced = cards.getQuestionsMarkedForPractice();
        ScreenshotUtils.checkpoint(data.getTopic() + " results");

        AssertionUtils.softAssertEquals(results.getHeading(), data.getTopic() + ": done!", "Results heading");
        AssertionUtils.softAssertEquals(results.getScoreText(), data.getExpectedScore(), "Score");
        AssertionUtils.softAssertEquals(results.getPercentage(), data.getExpectedPercent(), "Percentage");
        AssertionUtils.softAssertEquals(results.getMissedQuestions().size(), data.getExpectedMissedCount(), "Missed cards count");
        AssertionUtils.softAssertEquals(results.getMissedQuestions(), practiced, "Missed cards are the ones marked Need practice");
        boolean hasMissed = data.getExpectedMissedCount() > 0;
        AssertionUtils.softAssertEquals(results.isPracticeAgainDisplayed(), hasMissed, "Practice again button shown only when cards were missed");
        if (hasMissed) {
            AssertionUtils.softAssertEquals(results.getPracticeAgainText(),
                    "Practice these " + data.getExpectedMissedCount() + " again", "Practice again button text");
        }
    }

    @Test(dataProvider = "scoreData", dataProviderClass = TestDataProviders.class,
            description = "TC_026, TC_027: Score percentage = known / total x 100, rounded to a whole number",
            groups = {"regression", "results"})
    public void verifyScorePercentage(ScoreData data) {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic(data.getTopic());
        if (data.getFirstRoundKnown() >= 0) {
            // first round leaves (7 - firstRoundKnown) cards; the scored round is the practice deck
            cards = cards.answerDeck(data.getFirstRoundKnown()).practiceMissedAgain();
        }
        ResultsPage results = cards.answerDeck(data.getKnownCount());

        AssertionUtils.softAssertEquals(results.getScoreText(), data.getExpectedScore(), "Score");
        AssertionUtils.softAssertEquals(results.getPercentage(), data.getExpectedPercent(), "Percentage");
        AssertionUtils.softAssertTrue(results.getSummaryText().matches("You knew \\d+% of these cards\\."),
                "Percentage is a whole number without decimals: '" + results.getSummaryText() + "'");
    }

    @Test(dataProvider = "resultsData", dataProviderClass = TestDataProviders.class,
            description = "Known cards are saved on the home screen and kept after a page reload", groups = {"regression", "results"})
    public void verifyProgressSavedAfterReload(ResultsData data) {
        HomePage home = pages().homePage().waitUntilLoaded()
                .openTopic(data.getTopic())
                .answerDeck(data.getKnownCount())
                .goToAllTopics();
        String expected = data.getKnownCount() + " / 7 known";
        AssertionUtils.softAssertEquals(home.getTopicProgress(data.getTopic()), expected, "Progress on home screen");

        new WebDriverUtils(driver()).refresh();
        home.waitUntilLoaded();
        AssertionUtils.softAssertEquals(home.getTopicProgress(data.getTopic()), expected, "Progress after reload");
        AssertionUtils.softAssertTrue(home.getProgressBarWidth(data.getTopic()).startsWith(
                data.getKnownCount() == 0 ? "0" : data.getKnownCount() == 7 ? "100" : String.valueOf(data.getKnownCount() * 100 / 7)),
                "Progress bar width matches known cards");
    }

    @Test(description = "TC_029: 'Practice these N again' runs only the missed cards and updates progress", groups = {"regression", "results"})
    public void verifyPracticeMissedCardsAgain() {
        FlashcardPage cards = pages().homePage().waitUntilLoaded().openTopic("TestNG");
        ResultsPage results = cards.answerDeck(5);
        List<String> missed = results.getMissedQuestions();

        FlashcardPage practice = results.practiceMissedAgain();
        AssertionUtils.assertEquals(practice.getCounterText(), "Card 1 of " + missed.size(), "Practice deck size");
        AssertionUtils.softAssertEquals(practice.getQuestion(), missed.getFirst(), "Practice starts with the first missed card");

        ResultsPage second = practice.answerDeck(missed.size());
        AssertionUtils.softAssertEquals(second.getScoreText(), missed.size() + " / " + missed.size(), "Score of practice round");
        AssertionUtils.softAssertFalse(second.isPracticeAgainDisplayed(), "No practice button when everything is known");

        HomePage home = second.goToAllTopics();
        AssertionUtils.softAssertEquals(home.getTopicProgress("TestNG"), "7 / 7 known", "All TestNG cards known after practice");
    }

    @Test(description = "TC_029: 'Restart topic' starts the full deck again from card 1", groups = {"regression", "results"})
    public void verifyRestartTopic() {
        ResultsPage results = pages().homePage().waitUntilLoaded().openTopic("JavaScript").answerDeck(4);

        FlashcardPage cards = results.restartTopic();
        AssertionUtils.softAssertEquals(cards.getCounterText(), "Card 1 of 7", "Counter after restart");
        AssertionUtils.softAssertEquals(cards.getTopicTitle(), "JavaScript", "Topic after restart");
        AssertionUtils.softAssertFalse(cards.isFlipped(), "Card starts on the question side");
    }
}
