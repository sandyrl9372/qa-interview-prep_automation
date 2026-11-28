package org.sandyrl9372.tests;

import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.pages.HomePage;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.testng.annotations.Test;

/**
 * Reset progress: needs two clicks and then clears every topic.
 */
public class ResetProgressTest extends BaseTest {

    @Test(description = "Reset progress asks for a second click and then clears all progress", groups = {"regression", "reset"})
    public void verifyResetProgressNeedsTwoClicks() {
        HomePage home = pages().homePage().waitUntilLoaded()
                .openTopic("Java").answerDeck(3).goToAllTopics()
                .openTopic("SQL").answerDeck(7).goToAllTopics();
        AssertionUtils.assertEquals(home.getTopicProgress("Java"), "3 / 7 known", "Java progress before reset");
        AssertionUtils.assertEquals(home.getTopicProgress("SQL"), "7 / 7 known", "SQL progress before reset");

        home.clickResetProgress();
        ScreenshotUtils.checkpoint("Reset confirmation shown");
        AssertionUtils.softAssertEquals(home.getResetButtonText(), "Click again to erase all progress", "Confirm text after first click");
        AssertionUtils.softAssertEquals(home.getTopicProgress("Java"), "3 / 7 known", "Progress kept after first click");

        home.clickResetProgress();
        AssertionUtils.softAssertEquals(home.getResetButtonText(), "Reset progress", "Link text after reset");
        for (String progress : home.getAllTopicProgress()) {
            AssertionUtils.softAssertEquals(progress, "0 / 7 known", "Topic progress after reset");
        }
    }
}
