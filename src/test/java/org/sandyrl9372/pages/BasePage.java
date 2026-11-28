package org.sandyrl9372.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.PageFactory;
import org.sandyrl9372.utils.WebDriverUtils;

/**
 * Parent of all page objects: initialises {@code @FindBy} elements and gives each page {@link WebDriverUtils}.
 */
public abstract class BasePage {

    private static final Logger log = LogManager.getLogger(BasePage.class);

    /** Driver of the current thread. */
    protected final WebDriver driver;
    /** Element actions with waits, highlight, logging and reporting. */
    protected final WebDriverUtils utils;

    /**
     * Initialises the page elements.
     *
     * @param driver driver of the current thread
     */
    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.utils = new WebDriverUtils(driver);
        PageFactory.initElements(driver, this);
        log.debug("Page initialised: {}", getClass().getSimpleName());
    }

    /** @return current page title */
    public String getPageTitle() {
        return utils.getTitle();
    }
}
