package org.sandyrl9372.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;

/**
 * Creates page objects once per test and returns them on demand.
 */
public class PageObjectManager {

    private static final Logger log = LogManager.getLogger(PageObjectManager.class);
    private final WebDriver driver;
    private HomePage homePage;
    private FlashcardPage flashcardPage;
    private ResultsPage resultsPage;

    /**
     * @param driver driver of the current thread
     */
    public PageObjectManager(WebDriver driver) {
        this.driver = driver;
        log.debug("PageObjectManager created for thread {}", Thread.currentThread().getName());
    }

    /** @return home page */
    public HomePage homePage() {
        if (homePage == null) {
            homePage = new HomePage(driver);
        }
        return homePage;
    }

    /** @return flashcard page */
    public FlashcardPage flashcardPage() {
        if (flashcardPage == null) {
            flashcardPage = new FlashcardPage(driver);
        }
        return flashcardPage;
    }

    /** @return results page */
    public ResultsPage resultsPage() {
        if (resultsPage == null) {
            resultsPage = new ResultsPage(driver);
        }
        return resultsPage;
    }
}
