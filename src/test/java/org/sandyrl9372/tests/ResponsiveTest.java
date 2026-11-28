package org.sandyrl9372.tests;

import org.openqa.selenium.By;
import org.sandyrl9372.base.BaseTest;
import org.sandyrl9372.dataproviders.TestDataProviders;
import org.sandyrl9372.models.ResponsiveData;
import org.sandyrl9372.pages.FlashcardPage;
import org.sandyrl9372.pages.HomePage;
import org.sandyrl9372.pages.ResultsPage;
import org.sandyrl9372.utils.AssertionUtils;
import org.sandyrl9372.utils.ScreenshotUtils;
import org.sandyrl9372.utils.WebDriverUtils;
import org.testng.annotations.Test;

/**
 * Responsive layout on mobile and tablet sizes: no horizontal scroll and every button inside the screen.
 * Covers TC_036, TC_037. Visual quality (spacing, overlap) still needs a manual look at the screenshots.
 */
public class ResponsiveTest extends BaseTest {

    @Test(dataProvider = "responsiveData", dataProviderClass = TestDataProviders.class,
            description = "TC_036, TC_037: Home, topic, flipped card and results fit the screen width",
            groups = {"regression", "responsive"})
    public void verifyLayoutFitsViewport(ResponsiveData data) {
        WebDriverUtils utils = utils();
        utils.setViewportSize(data.getWidth(), data.getHeight(), data.isMobile());
        String size = data.getWidth() + "x" + data.getHeight();

        HomePage home = pages().homePage().waitUntilLoaded();
        ScreenshotUtils.checkpoint("Home at " + size);
        checkScreen(utils, "Home", By.cssSelector("button.topic, button.link-button"));

        FlashcardPage cards = home.openTopic("API Testing");
        checkScreen(utils, "Flashcard", By.cssSelector("button.card, .topbar .link-button"));

        cards.flipCard();
        ScreenshotUtils.checkpoint("Flipped card at " + size);
        checkScreen(utils, "Flipped card", By.cssSelector("button.card, button.btn"));

        ResultsPage results = cards.answerDeck(5);
        ScreenshotUtils.checkpoint("Results at " + size);
        checkScreen(utils, "Results", By.cssSelector(".results button"));
        AssertionUtils.softAssertEquals(results.getScoreText(), "5 / 7", "Results work at " + size);
    }

    // no horizontal scroll and all buttons inside the viewport width
    private void checkScreen(WebDriverUtils utils, String screen, By buttons) {
        AssertionUtils.softAssertFalse(utils.hasHorizontalScroll(), screen + ": no horizontal scroll");
        AssertionUtils.softAssertTrue(utils.isWithinViewportWidth(buttons, screen + " buttons"), screen + ": buttons fit the screen width");
    }
}
