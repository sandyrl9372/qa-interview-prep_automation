package org.sandyrl9372.tests;

import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.config.EnvDataManager;
import org.sandyrl9372.dataproviders.TestDataProviders;
import org.sandyrl9372.models.HomeData;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.sandyrl9372.utils.WebDriverUtils;
import org.openqa.selenium.By;
import org.testng.annotations.Test;

/**
 * Browser navigation: Back button and unknown URLs. Covers TC_023, TC_035.
 */
public class NavigationTest extends BaseTest {

    /**
     * Known defect: the app does not add topic screens to browser history, so Back leaves the app.
     * In group {@code known-defect}, which testng.xml excludes until the app is fixed.
     */
    @Test(description = "TC_023: Browser Back from a topic returns to All Topics (KNOWN DEFECT: Back leaves the app)",
            groups = {"regression", "navigation", "known-defect"})
    public void verifyBrowserBackReturnsToAllTopics() {
        pages().homePage().waitUntilLoaded().openTopic("Selenium");
        WebDriverUtils utils = utils();

        utils.navigateBack();
        ScreenshotUtils.checkpoint("After browser Back");
        AssertionUtils.softAssertTrue(utils.getCurrentUrl().startsWith(EnvDataManager.getUrl()), "Still inside the app after Back");
        AssertionUtils.softAssertTrue(utils.isDisplayed(By.cssSelector("button.topic"), "Topic cards"), "All Topics shown after Back");
    }

    @Test(dataProvider = "homeData", dataProviderClass = TestDataProviders.class,
            description = "TC_035: An unknown URL shows a not-found page or the home page, never a blank screen",
            groups = {"regression", "navigation"})
    public void verifyUnknownUrl(HomeData data) {
        WebDriverUtils utils = utils();
        utils.openUrl(EnvDataManager.getUrl() + data.getUnknownPath());
        ScreenshotUtils.checkpoint("Unknown URL");

        String title = utils.getTitle();
        String body = utils.getText(By.tagName("body"), "Page body");
        boolean notFoundPage = title.contains("404") || body.toLowerCase().contains("not found") || body.contains("doesn");
        boolean homePage = utils.isDisplayed(By.cssSelector("button.topic"), "Topic cards");
        AssertionUtils.softAssertTrue(notFoundPage || homePage, "Not-found page or home page shown (title '" + title + "')");
        AssertionUtils.softAssertFalse(body.isBlank(), "Page is not blank");
    }
}
