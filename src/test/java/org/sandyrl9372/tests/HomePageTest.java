package org.sandyrl9372.tests;

import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.dataproviders.TestDataProviders;
import org.sandyrl9372.models.HomeData;
import org.sandyrl9372.pages.HomePage;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.sandyrl9372.utils.WebDriverUtils;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Home / All Topics: app load, topic list, fresh progress, console errors and load time.
 * Covers TC_001, TC_002, TC_004, TC_040 (and TC_042 when run with -Denv=qa).
 */
public class HomePageTest extends BaseTest {

    @Test(dataProvider = "homeData", dataProviderClass = TestDataProviders.class,
            description = "TC_001: App loads with the right title, heading and topic list", groups = {"smoke", "home"})
    public void verifyAppLoads(HomeData data) {
        HomePage home = pages().homePage().waitUntilLoaded();
        ScreenshotUtils.checkpoint("Home screen loaded");

        AssertionUtils.softAssertEquals(home.getPageTitle(), data.getPageTitle(), "Browser tab title");
        AssertionUtils.softAssertEquals(home.getHeading(), data.getHeading(), "Home heading");
        AssertionUtils.softAssertEquals(home.getSubtitle(), data.getSubtitle(), "Home subtitle");
        AssertionUtils.softAssertTrue(home.getTopicCount() > 0, "Topic list is visible");
        AssertionUtils.softAssertEquals(home.getResetButtonText(), "Reset progress", "Reset link text");
    }

    @Test(dataProvider = "homeData", dataProviderClass = TestDataProviders.class,
            description = "TC_002: All topics are listed with the right names and order", groups = {"smoke", "home"})
    public void verifyAllTopicsListed(HomeData data) {
        HomePage home = pages().homePage().waitUntilLoaded();

        AssertionUtils.assertEquals(home.getTopicCount(), data.getTopics().size(), "Number of topic cards");
        AssertionUtils.assertEquals(home.getTopicNames(), data.getTopics(), "Topic names and order");
    }

    @Test(dataProvider = "homeData", dataProviderClass = TestDataProviders.class,
            description = "On a fresh visit every topic shows 0 known and an empty progress bar", groups = {"regression", "home"})
    public void verifyFreshProgressIsZero(HomeData data) {
        HomePage home = pages().homePage().waitUntilLoaded();
        String expected = "0 / " + data.getCardsPerTopic() + " known";

        List<String> progress = home.getAllTopicProgress();
        AssertionUtils.softAssertEquals(progress.size(), data.getTopics().size(), "Progress labels count");
        for (int i = 0; i < progress.size(); i++) {
            AssertionUtils.softAssertEquals(progress.get(i), expected, "Progress of " + data.getTopics().get(i));
        }
        AssertionUtils.softAssertEquals(home.getProgressBarWidth("Selenium"), "0%", "Selenium progress bar width");
    }

    @Test(description = "TC_004: No JavaScript errors in the browser console on page load (Chrome/Edge)",
            groups = {"regression", "home"})
    public void verifyNoConsoleErrorsOnLoad() {
        WebDriverUtils utils = utils();
        if (!utils.supportsBrowserLogs()) {
            throw new SkipException("Browser console logs are not available on this browser (Chrome/Edge only)");
        }
        pages().homePage().waitUntilLoaded();

        List<String> errors = utils.getBrowserConsoleErrors();
        AssertionUtils.assertTrue(errors.isEmpty(), "No console errors on load, found: " + errors);
    }

    @Test(dataProvider = "homeData", dataProviderClass = TestDataProviders.class,
            description = "TC_040: Home page shows its topics within the allowed load time (fresh browser cache)",
            groups = {"regression", "performance"})
    public void verifyPageLoadTime(HomeData data) {
        pages().homePage().waitUntilLoaded();
        long loadMs = utils().getTimeSinceNavigationStartMs();

        AssertionUtils.assertTrue(loadMs <= data.getMaxPageLoadMs(),
                "Home page visible in " + loadMs + " ms (limit " + data.getMaxPageLoadMs() + " ms)");
    }
}
