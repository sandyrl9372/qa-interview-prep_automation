package org.sandyrl9372.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.sandyrl9372.config.ConfigManager;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.enums.WaitCondition;
import org.sandyrl9372.exceptions.FrameworkException;
import org.sandyrl9372.reports.ExtentLogger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Common WebDriver actions. Every action goes through one {@code perform} method that
 * waits, highlights, acts, logs (Log4j + Extent) and throws a clear {@link FrameworkException} on failure.
 * Methods accept a {@link By} or a {@link WebElement} plus a readable element name.
 * List and table positions are <b>1-based</b>.
 */
public class WebDriverUtils {

    private static final Logger log = LogManager.getLogger(WebDriverUtils.class);

    private final WebDriver driver;
    private final int waitSeconds;
    private final Duration polling;
    private final boolean highlight;
    private final String highlightColor;
    private final int highlightDurationMs;

    // element to act on: a locator or an element, plus its readable name
    private record Target(By locator, WebElement element, String name) {
        String describe() {
            return "'" + name + "' [" + (locator != null ? locator : element) + "]";
        }
    }

    /**
     * Creates utils with explicit wait and highlight settings from config.
     *
     * @param driver current WebDriver
     */
    public WebDriverUtils(WebDriver driver) {
        this(driver, ConfigManager.getInstance().getExplicitWait(), ConfigManager.getInstance().isHighlightElement());
    }

    /**
     * Creates utils with a custom explicit wait and highlight setting.
     *
     * @param driver      current WebDriver
     * @param waitSeconds explicit wait in seconds
     * @param highlight   true to highlight elements before acting
     */
    public WebDriverUtils(WebDriver driver, int waitSeconds, boolean highlight) {
        ConfigManager config = ConfigManager.getInstance();
        this.driver = driver;
        this.waitSeconds = waitSeconds;
        this.polling = Duration.ofMillis(config.getPollingIntervalMs());
        this.highlight = highlight;
        this.highlightColor = config.getHighlightColor();
        this.highlightDurationMs = config.getHighlightDurationMs();
    }

    // =====================================================================
    // Core: perform + private helpers
    // =====================================================================

    // runs any action: retries on stale element, logs once, wraps failures in FrameworkException
    private <T> T perform(String actionName, String context, Supplier<T> action, Function<T, String> passMessage) {
        for (int attempt = 0; ; attempt++) {
            try {
                T result = action.get();
                if (passMessage != null) {
                    logPass(passMessage.apply(result));
                }
                return result;
            } catch (StaleElementReferenceException e) {
                if (attempt >= FrameworkConstants.STALE_ELEMENT_RETRIES) {
                    throw handleException(actionName, context, e);
                }
                log.warn("Stale element while trying to {} {} - retry {}/{}", actionName, context,
                        attempt + 1, FrameworkConstants.STALE_ELEMENT_RETRIES);
            } catch (FrameworkException e) {
                throw e;
            } catch (Exception e) {
                throw handleException(actionName, context, e);
            }
        }
    }

    // element action: wait for the condition, highlight, then run the operation
    private <T> T perform(String actionName, Target target, WaitCondition condition,
                          Function<WebElement, T> operation, Function<T, String> passMessage) {
        return perform(actionName, target.describe(),
                () -> operation.apply(highlightElement(waitFor(target, condition))), passMessage);
    }

    // waits until the target meets the condition and returns the element
    private WebElement waitFor(Target target, WaitCondition condition) {
        log.debug("Waiting up to {}s for {} to be {}", waitSeconds, target.describe(), condition);
        WebDriverWait wait = newWait();
        if (target.locator() != null) {
            return switch (condition) {
                case PRESENT -> wait.until(ExpectedConditions.presenceOfElementLocated(target.locator()));
                case VISIBLE -> wait.until(ExpectedConditions.visibilityOfElementLocated(target.locator()));
                case CLICKABLE -> wait.until(ExpectedConditions.elementToBeClickable(target.locator()));
            };
        }
        return switch (condition) {
            case PRESENT -> target.element();
            case VISIBLE -> wait.until(ExpectedConditions.visibilityOf(target.element()));
            case CLICKABLE -> wait.until(ExpectedConditions.elementToBeClickable(target.element()));
        };
    }

    // explicit wait with configured timeout and polling
    private WebDriverWait newWait() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(waitSeconds), polling);
        wait.ignoring(StaleElementReferenceException.class);
        return wait;
    }

    // outlines the element briefly without blocking the test
    private WebElement highlightElement(WebElement element) {
        if (highlight) {
            try {
                js().executeScript("const e=arguments[0],o=e.style.outline;e.style.outline='3px solid " + highlightColor
                        + "';setTimeout(()=>{e.style.outline=o;}," + highlightDurationMs + ");", element);
            } catch (Exception e) {
                log.debug("Highlight skipped: {}", e.getMessage());
            }
        }
        return element;
    }

    // logs a passed step to Log4j and Extent
    private void logPass(String message) {
        log.info(message);
        ExtentLogger.info(message);
    }

    // logs a failed step to Log4j and Extent
    private void logFail(String message, Throwable cause) {
        log.error(message, cause);
        ExtentLogger.fail(message);
    }

    // builds a readable FrameworkException from any failure
    private FrameworkException handleException(String actionName, String context, Exception e) {
        String reason = e instanceof TimeoutException
                ? "not ready within " + waitSeconds + "s"
                : e.getClass().getSimpleName() + ": " + firstLine(e.getMessage());
        String message = "Failed to " + actionName + " " + context + " - " + reason;
        logFail(message, e);
        return new FrameworkException(message, e);
    }

    // first line of an exception message (Selenium messages are long)
    private static String firstLine(String message) {
        if (message == null) {
            return "";
        }
        int nl = message.indexOf('\n');
        return nl > 0 ? message.substring(0, nl) : message;
    }

    // builds a target from a locator
    private static Target target(By locator, String name) {
        return new Target(locator, null, name);
    }

    // builds a target from an element
    private static Target target(WebElement element, String name) {
        return new Target(null, element, name);
    }

    // masks values typed into password/secret fields
    private static String maskIfSecret(String elementName, String value) {
        String n = elementName == null ? "" : elementName.toLowerCase(Locale.ROOT);
        return n.contains("password") || n.contains("secret") || n.contains("token") ? FrameworkConstants.MASK : value;
    }

    // JavaScript executor of the driver
    private JavascriptExecutor js() {
        return (JavascriptExecutor) driver;
    }

    // =====================================================================
    // Basic element actions
    // =====================================================================

    /**
     * Clicks the element after waiting for it to be clickable.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not clickable within the explicit wait
     */
    public void click(By locator, String elementName) {
        doClick(target(locator, elementName));
    }

    /**
     * Clicks the element after waiting for it to be clickable.
     *
     * @param element     element to click
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not clickable within the explicit wait
     */
    public void click(WebElement element, String elementName) {
        doClick(target(element, elementName));
    }

    // shared click implementation
    private void doClick(Target t) {
        perform("click", t, WaitCondition.CLICKABLE, e -> {
            e.click();
            return null;
        }, r -> "Clicked " + t.name());
    }

    /**
     * Clears the field and types the text (values of password fields are masked in logs).
     *
     * @param locator     locator of the field
     * @param text        text to type
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the field is not visible within the explicit wait
     */
    public void type(By locator, String text, String elementName) {
        doType(target(locator, elementName), text);
    }

    /**
     * Clears the field and types the text (values of password fields are masked in logs).
     *
     * @param element     field element
     * @param text        text to type
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the field is not visible within the explicit wait
     */
    public void type(WebElement element, String text, String elementName) {
        doType(target(element, elementName), text);
    }

    // shared type implementation
    private void doType(Target t, String text) {
        perform("type into", t, WaitCondition.VISIBLE, e -> {
            e.clear();
            e.sendKeys(text);
            return null;
        }, r -> "Typed '" + maskIfSecret(t.name(), text) + "' into " + t.name());
    }

    /**
     * Clears the text of a field.
     *
     * @param locator     locator of the field
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the field is not visible within the explicit wait
     */
    public void clear(By locator, String elementName) {
        doClear(target(locator, elementName));
    }

    /**
     * Clears the text of a field.
     *
     * @param element     field element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the field is not visible within the explicit wait
     */
    public void clear(WebElement element, String elementName) {
        doClear(target(element, elementName));
    }

    // shared clear implementation
    private void doClear(Target t) {
        perform("clear", t, WaitCondition.VISIBLE, e -> {
            e.clear();
            return null;
        }, r -> "Cleared " + t.name());
    }

    /**
     * Returns the visible text of an element.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @return trimmed visible text
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public String getText(By locator, String elementName) {
        return doGetText(target(locator, elementName));
    }

    /**
     * Returns the visible text of an element.
     *
     * @param element     element
     * @param elementName readable name used in logs and report
     * @return trimmed visible text
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public String getText(WebElement element, String elementName) {
        return doGetText(target(element, elementName));
    }

    // shared getText implementation
    private String doGetText(Target t) {
        return perform("get text of", t, WaitCondition.VISIBLE, e -> e.getText().trim(),
                text -> "Text of " + t.name() + " is '" + text + "'");
    }

    /**
     * Returns an HTML attribute of an element (e.g. {@code class}, {@code aria-label}).
     *
     * @param locator     locator of the element
     * @param attribute   attribute name
     * @param elementName readable name used in logs and report
     * @return attribute value, or null
     * @throws FrameworkException if the element is not present within the explicit wait
     */
    public String getAttribute(By locator, String attribute, String elementName) {
        return doGetAttribute(target(locator, elementName), attribute);
    }

    /**
     * Returns an HTML attribute of an element (e.g. {@code class}, {@code aria-label}).
     *
     * @param element     element
     * @param attribute   attribute name
     * @param elementName readable name used in logs and report
     * @return attribute value, or null
     * @throws FrameworkException if the element cannot be read
     */
    public String getAttribute(WebElement element, String attribute, String elementName) {
        return doGetAttribute(target(element, elementName), attribute);
    }

    // shared attribute implementation
    private String doGetAttribute(Target t, String attribute) {
        return perform("get attribute '" + attribute + "' of", t, WaitCondition.PRESENT, e -> e.getDomAttribute(attribute),
                v -> "Attribute '" + attribute + "' of " + t.name() + " is '" + v + "'");
    }

    /**
     * Returns a DOM property of an element (e.g. {@code value}, {@code textContent}).
     *
     * @param locator     locator of the element
     * @param property    property name
     * @param elementName readable name used in logs and report
     * @return property value, or null
     * @throws FrameworkException if the element is not present within the explicit wait
     */
    public String getProperty(By locator, String property, String elementName) {
        return doGetProperty(target(locator, elementName), property);
    }

    /**
     * Returns a DOM property of an element (e.g. {@code value}, {@code textContent}).
     *
     * @param element     element
     * @param property    property name
     * @param elementName readable name used in logs and report
     * @return property value, or null
     * @throws FrameworkException if the element cannot be read
     */
    public String getProperty(WebElement element, String property, String elementName) {
        return doGetProperty(target(element, elementName), property);
    }

    // shared property implementation
    private String doGetProperty(Target t, String property) {
        return perform("get property '" + property + "' of", t, WaitCondition.PRESENT, e -> {
            String v = e.getDomProperty(property);
            return v == null ? null : v.trim();
        }, v -> "Property '" + property + "' of " + t.name() + " is '" + v + "'");
    }

    /**
     * Checks if an element is displayed right now (no waiting, never throws).
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs
     * @return true when at least one matching element is displayed
     */
    public boolean isDisplayed(By locator, String elementName) {
        try {
            boolean shown = driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
            log.debug("{} displayed: {}", elementName, shown);
            return shown;
        } catch (Exception e) {
            log.debug("{} not displayed: {}", elementName, e.getMessage());
            return false;
        }
    }

    /**
     * Checks if an element is displayed right now (no waiting, never throws).
     *
     * @param element     element
     * @param elementName readable name used in logs
     * @return true when the element is displayed
     */
    public boolean isDisplayed(WebElement element, String elementName) {
        try {
            return element.isDisplayed();
        } catch (Exception e) {
            log.debug("{} not displayed: {}", elementName, e.getMessage());
            return false;
        }
    }

    /**
     * Checks if an element is enabled.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @return true when enabled
     * @throws FrameworkException if the element is not present within the explicit wait
     */
    public boolean isEnabled(By locator, String elementName) {
        Target t = target(locator, elementName);
        return perform("check enabled state of", t, WaitCondition.PRESENT, WebElement::isEnabled,
                v -> t.name() + " enabled: " + v);
    }

    /**
     * Checks if a checkbox/radio/option is selected.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @return true when selected
     * @throws FrameworkException if the element is not present within the explicit wait
     */
    public boolean isSelected(By locator, String elementName) {
        Target t = target(locator, elementName);
        return perform("check selected state of", t, WaitCondition.PRESENT, WebElement::isSelected,
                v -> t.name() + " selected: " + v);
    }

    /**
     * Sends a keyboard key to an element, e.g. {@code Keys.ENTER}.
     *
     * @param locator     locator of the element
     * @param key         key to press
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public void pressKey(By locator, Keys key, String elementName) {
        Target t = target(locator, elementName);
        perform("press " + key.name() + " on", t, WaitCondition.VISIBLE, e -> {
            e.sendKeys(key);
            return null;
        }, r -> "Pressed " + key.name() + " on " + t.name());
    }

    // =====================================================================
    // Dropdowns
    // =====================================================================

    /**
     * Selects a dropdown option by its visible text.
     *
     * @param locator     locator of the {@code select}
     * @param text        option text
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the dropdown or option is not found
     */
    public void selectByVisibleText(By locator, String text, String elementName) {
        doSelect(target(locator, elementName), "text '" + text + "'", s -> s.selectByVisibleText(text));
    }

    /**
     * Selects a dropdown option by its visible text.
     *
     * @param element     {@code select} element
     * @param text        option text
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the dropdown or option is not found
     */
    public void selectByVisibleText(WebElement element, String text, String elementName) {
        doSelect(target(element, elementName), "text '" + text + "'", s -> s.selectByVisibleText(text));
    }

    /**
     * Selects a dropdown option by its value attribute.
     *
     * @param locator     locator of the {@code select}
     * @param value       option value
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the dropdown or option is not found
     */
    public void selectByValue(By locator, String value, String elementName) {
        doSelect(target(locator, elementName), "value '" + value + "'", s -> s.selectByValue(value));
    }

    /**
     * Selects a dropdown option by position.
     *
     * @param locator     locator of the {@code select}
     * @param position    option position (1-based)
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the dropdown or option is not found
     */
    public void selectByIndex(By locator, int position, String elementName) {
        doSelect(target(locator, elementName), "position " + position, s -> s.selectByIndex(position - 1));
    }

    // shared select implementation
    private void doSelect(Target t, String what, java.util.function.Consumer<Select> selector) {
        perform("select " + what + " in", t, WaitCondition.VISIBLE, e -> {
            selector.accept(new Select(e));
            return null;
        }, r -> "Selected " + what + " in " + t.name());
    }

    /**
     * Returns the text of all dropdown options.
     *
     * @param locator     locator of the {@code select}
     * @param elementName readable name used in logs and report
     * @return option texts
     * @throws FrameworkException if the dropdown is not visible within the explicit wait
     */
    public List<String> getDropdownOptions(By locator, String elementName) {
        Target t = target(locator, elementName);
        return perform("get options of", t, WaitCondition.VISIBLE,
                e -> new Select(e).getOptions().stream().map(o -> o.getText().trim()).toList(),
                v -> t.name() + " options: " + v);
    }

    /**
     * Returns the text of the selected dropdown options.
     *
     * @param locator     locator of the {@code select}
     * @param elementName readable name used in logs and report
     * @return selected option texts
     * @throws FrameworkException if the dropdown is not visible within the explicit wait
     */
    public List<String> getSelectedOptions(By locator, String elementName) {
        Target t = target(locator, elementName);
        return perform("get selected options of", t, WaitCondition.VISIBLE,
                e -> new Select(e).getAllSelectedOptions().stream().map(o -> o.getText().trim()).toList(),
                v -> t.name() + " selected: " + v);
    }

    // =====================================================================
    // Mouse and JavaScript
    // =====================================================================

    /**
     * Moves the mouse over an element.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public void hover(By locator, String elementName) {
        doMouse(target(locator, elementName), "hover over", (a, e) -> a.moveToElement(e));
    }

    /**
     * Moves the mouse over an element.
     *
     * @param element     element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public void hover(WebElement element, String elementName) {
        doMouse(target(element, elementName), "hover over", (a, e) -> a.moveToElement(e));
    }

    /**
     * Double-clicks an element.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public void doubleClick(By locator, String elementName) {
        doMouse(target(locator, elementName), "double-click", (a, e) -> a.doubleClick(e));
    }

    /**
     * Right-clicks an element.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not visible within the explicit wait
     */
    public void rightClick(By locator, String elementName) {
        doMouse(target(locator, elementName), "right-click", (a, e) -> a.contextClick(e));
    }

    // shared Actions implementation
    private void doMouse(Target t, String action, java.util.function.BiFunction<Actions, WebElement, Actions> builder) {
        perform(action, t, WaitCondition.VISIBLE, e -> {
            builder.apply(new Actions(driver), e).perform();
            return null;
        }, r -> capitalize(action) + " " + t.name());
    }

    /**
     * Drags one element onto another.
     *
     * @param source     locator of the element to drag
     * @param target     locator of the drop target
     * @param sourceName readable name of the dragged element
     * @param targetName readable name of the drop target
     * @throws FrameworkException if either element is not visible within the explicit wait
     */
    public void dragAndDrop(By source, By target, String sourceName, String targetName) {
        Target from = target(source, sourceName);
        Target to = target(target, targetName);
        perform("drag", from.describe() + " to " + to.describe(), () -> {
            WebElement s = highlightElement(waitFor(from, WaitCondition.VISIBLE));
            WebElement d = highlightElement(waitFor(to, WaitCondition.VISIBLE));
            new Actions(driver).dragAndDrop(s, d).perform();
            return null;
        }, r -> "Dragged " + sourceName + " to " + targetName);
    }

    /**
     * Clicks an element with JavaScript (use when a normal click is blocked).
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not present within the explicit wait
     */
    public void jsClick(By locator, String elementName) {
        doJsClick(target(locator, elementName));
    }

    /**
     * Clicks an element with JavaScript (use when a normal click is blocked).
     *
     * @param element     element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element cannot be clicked
     */
    public void jsClick(WebElement element, String elementName) {
        doJsClick(target(element, elementName));
    }

    // shared JS click implementation
    private void doJsClick(Target t) {
        perform("JS click", t, WaitCondition.PRESENT, e -> {
            js().executeScript("arguments[0].click();", e);
            return null;
        }, r -> "JS clicked " + t.name());
    }

    /**
     * Scrolls an element into the middle of the view.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not present within the explicit wait
     */
    public void scrollIntoView(By locator, String elementName) {
        doScroll(target(locator, elementName));
    }

    /**
     * Scrolls an element into the middle of the view.
     *
     * @param element     element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element cannot be scrolled to
     */
    public void scrollIntoView(WebElement element, String elementName) {
        doScroll(target(element, elementName));
    }

    // shared scroll implementation
    private void doScroll(Target t) {
        perform("scroll to", t, WaitCondition.PRESENT, e -> {
            js().executeScript("arguments[0].scrollIntoView({block:'center'});", e);
            return null;
        }, r -> "Scrolled to " + t.name());
    }

    /**
     * Scrolls to the top of the page.
     *
     * @throws FrameworkException if the script fails
     */
    public void scrollToTop() {
        perform("scroll to top", "page", () -> js().executeScript("window.scrollTo(0,0);"), r -> "Scrolled to top");
    }

    /**
     * Scrolls to the bottom of the page.
     *
     * @throws FrameworkException if the script fails
     */
    public void scrollToBottom() {
        perform("scroll to bottom", "page",
                () -> js().executeScript("window.scrollTo(0,document.body.scrollHeight);"), r -> "Scrolled to bottom");
    }

    /**
     * Runs JavaScript in the page.
     *
     * @param script JavaScript code
     * @param args   values available as {@code arguments[i]}
     * @return script result
     * @throws FrameworkException if the script fails
     */
    public Object executeScript(String script, Object... args) {
        log.debug("Executing script: {}", script);
        return perform("execute script", "", () -> js().executeScript(script, args), null);
    }

    // =====================================================================
    // File upload
    // =====================================================================

    /**
     * Uploads a file from {@code upload.dir} through a file input (works headless and on Grid).
     * <p>Example: {@code uploadFile(fileInput, "sample.txt", "Resume upload")}</p>
     *
     * @param locator     locator of the {@code input type=file}
     * @param fileName    file name inside {@code upload.dir}
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the file does not exist or the upload fails
     */
    public void uploadFile(By locator, String fileName, String elementName) {
        doUpload(target(locator, elementName), fileName);
    }

    /**
     * Uploads a file from {@code upload.dir} through a file input (works headless and on Grid).
     *
     * @param element     {@code input type=file} element
     * @param fileName    file name inside {@code upload.dir}
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the file does not exist or the upload fails
     */
    public void uploadFile(WebElement element, String fileName, String elementName) {
        doUpload(target(element, elementName), fileName);
    }

    // shared upload implementation
    private void doUpload(Target t, String fileName) {
        Path file = Paths.get(FrameworkConstants.PROJECT_DIR, ConfigManager.getInstance().getUploadDir(), fileName).toAbsolutePath();
        if (!Files.exists(file)) {
            log.error("Upload file not found: {}", file);
            throw new FrameworkException("Upload file not found: " + file);
        }
        if (driver instanceof RemoteWebDriver remote) {
            remote.setFileDetector(new LocalFileDetector());
        }
        perform("upload '" + fileName + "' to", t, WaitCondition.PRESENT, e -> {
            e.sendKeys(file.toString());
            return null;
        }, r -> "Uploaded '" + fileName + "' to " + t.name());
    }

    // =====================================================================
    // Alerts
    // =====================================================================

    /**
     * Waits for an alert and accepts it.
     *
     * @throws FrameworkException if no alert appears within the explicit wait
     */
    public void acceptAlert() {
        perform("accept", "alert", () -> {
            Alert alert = newWait().until(ExpectedConditions.alertIsPresent());
            alert.accept();
            return null;
        }, r -> "Accepted alert");
    }

    /**
     * Waits for an alert and dismisses it.
     *
     * @throws FrameworkException if no alert appears within the explicit wait
     */
    public void dismissAlert() {
        perform("dismiss", "alert", () -> {
            newWait().until(ExpectedConditions.alertIsPresent()).dismiss();
            return null;
        }, r -> "Dismissed alert");
    }

    /**
     * Waits for an alert and returns its text.
     *
     * @return alert text
     * @throws FrameworkException if no alert appears within the explicit wait
     */
    public String getAlertText() {
        return perform("read text of", "alert", () -> newWait().until(ExpectedConditions.alertIsPresent()).getText(),
                t -> "Alert text is '" + t + "'");
    }

    /**
     * Types text into a prompt alert and accepts it.
     *
     * @param text text to type
     * @throws FrameworkException if no alert appears within the explicit wait
     */
    public void typeInAlert(String text) {
        perform("type into", "alert", () -> {
            Alert alert = newWait().until(ExpectedConditions.alertIsPresent());
            alert.sendKeys(text);
            alert.accept();
            return null;
        }, r -> "Typed '" + text + "' into alert");
    }

    // =====================================================================
    // Windows / tabs
    // =====================================================================

    /** @return handle of the current window */
    public String getWindowHandle() {
        return driver.getWindowHandle();
    }

    /** @return number of open windows/tabs */
    public int getWindowCount() {
        return driver.getWindowHandles().size();
    }

    /**
     * Switches to the window whose title contains the text.
     *
     * @param titlePart part of the window title
     * @throws FrameworkException if no window has that title
     */
    public void switchToWindowByTitle(String titlePart) {
        perform("switch to window", "with title '" + titlePart + "'", () -> {
            String original = driver.getWindowHandle();
            for (String handle : driver.getWindowHandles()) {
                driver.switchTo().window(handle);
                if (driver.getTitle().contains(titlePart)) {
                    return handle;
                }
            }
            driver.switchTo().window(original);
            throw new FrameworkException("No window with title containing '" + titlePart + "'");
        }, h -> "Switched to window '" + titlePart + "'");
    }

    /**
     * Switches to a window by its open order.
     *
     * @param position window position (1-based)
     * @throws FrameworkException if the window does not exist
     */
    public void switchToWindowByIndex(int position) {
        perform("switch to window", "#" + position, () -> {
            List<String> handles = new ArrayList<>(driver.getWindowHandles());
            driver.switchTo().window(handles.get(position - 1));
            return null;
        }, r -> "Switched to window #" + position);
    }

    /**
     * Switches to a window by its handle.
     *
     * @param handle window handle
     * @throws FrameworkException if the window does not exist
     */
    public void switchToWindow(String handle) {
        perform("switch to window", handle, () -> driver.switchTo().window(handle), r -> "Switched to window " + handle);
    }

    /**
     * Opens a new tab, switches to it and loads the URL.
     *
     * @param url URL to open (null or empty for a blank tab)
     * @throws FrameworkException if the tab cannot be opened
     */
    public void openNewTab(String url) {
        perform("open new tab", url == null ? "" : url, () -> {
            driver.switchTo().newWindow(WindowType.TAB);
            if (url != null && !url.isBlank()) {
                driver.get(url);
            }
            return null;
        }, r -> "Opened new tab " + (url == null ? "" : url));
    }

    /**
     * Closes the current window and switches to the given one.
     *
     * @param handleToSwitch handle of the window to return to
     * @throws FrameworkException if switching fails
     */
    public void closeCurrentWindowAndSwitchTo(String handleToSwitch) {
        perform("close window and switch to", handleToSwitch, () -> {
            driver.close();
            driver.switchTo().window(handleToSwitch);
            return null;
        }, r -> "Closed window and switched back");
    }

    // =====================================================================
    // Frames
    // =====================================================================

    /**
     * Switches into a frame found by a locator.
     *
     * @param locator     locator of the frame
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the frame is not available within the explicit wait
     */
    public void switchToFrame(By locator, String elementName) {
        perform("switch to frame", target(locator, elementName).describe(), () ->
                newWait().until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(locator)), r -> "Switched to frame " + elementName);
    }

    /**
     * Switches into a frame by index.
     *
     * @param index frame index (0-based, as in Selenium)
     * @throws FrameworkException if the frame is not available within the explicit wait
     */
    public void switchToFrame(int index) {
        perform("switch to frame", "#" + index, () ->
                newWait().until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(index)), r -> "Switched to frame #" + index);
    }

    /**
     * Switches into a frame by name or id.
     *
     * @param nameOrId frame name or id
     * @throws FrameworkException if the frame is not available within the explicit wait
     */
    public void switchToFrame(String nameOrId) {
        perform("switch to frame", "'" + nameOrId + "'", () ->
                newWait().until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(nameOrId)), r -> "Switched to frame " + nameOrId);
    }

    /** Switches back to the main page. */
    public void switchToDefaultContent() {
        perform("switch to", "default content", () -> driver.switchTo().defaultContent(), r -> "Switched to main page");
    }

    /** Switches to the parent frame. */
    public void switchToParentFrame() {
        perform("switch to", "parent frame", () -> driver.switchTo().parentFrame(), r -> "Switched to parent frame");
    }

    // =====================================================================
    // Waits
    // =====================================================================

    /**
     * Waits until the element is visible.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @return visible element
     * @throws FrameworkException if not visible within the explicit wait
     */
    public WebElement waitForVisible(By locator, String elementName) {
        Target t = target(locator, elementName);
        return perform("wait for visibility of", t.describe(), () -> waitFor(t, WaitCondition.VISIBLE), null);
    }

    /**
     * Waits until the element is visible.
     *
     * @param element     element
     * @param elementName readable name used in logs and report
     * @return visible element
     * @throws FrameworkException if not visible within the explicit wait
     */
    public WebElement waitForVisible(WebElement element, String elementName) {
        Target t = target(element, elementName);
        return perform("wait for visibility of", t.describe(), () -> waitFor(t, WaitCondition.VISIBLE), null);
    }

    /**
     * Waits until the element is clickable.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @return clickable element
     * @throws FrameworkException if not clickable within the explicit wait
     */
    public WebElement waitForClickable(By locator, String elementName) {
        Target t = target(locator, elementName);
        return perform("wait for clickable", t.describe(), () -> waitFor(t, WaitCondition.CLICKABLE), null);
    }

    /**
     * Waits until the element is hidden or removed.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if still visible after the explicit wait
     */
    public void waitForInvisible(By locator, String elementName) {
        perform("wait for invisibility of", target(locator, elementName).describe(),
                () -> newWait().until(ExpectedConditions.invisibilityOfElementLocated(locator)), null);
    }

    /**
     * Waits until the element text contains the value.
     *
     * @param locator     locator of the element
     * @param text        expected text part
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the text does not appear within the explicit wait
     */
    public void waitForText(By locator, String text, String elementName) {
        perform("wait for text '" + text + "' in", target(locator, elementName).describe(),
                () -> newWait().until(ExpectedConditions.textToBePresentInElementLocated(locator, text)), null);
    }

    /**
     * Waits until an attribute of the element contains the value.
     *
     * @param locator     locator of the element
     * @param attribute   attribute name
     * @param value       expected value part
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the attribute does not match within the explicit wait
     */
    public void waitForAttributeContains(By locator, String attribute, String value, String elementName) {
        perform("wait for " + attribute + " to contain '" + value + "' on", target(locator, elementName).describe(),
                () -> newWait().until(ExpectedConditions.attributeContains(locator, attribute, value)), null);
    }

    /**
     * Waits until the number of matching elements equals the count.
     *
     * @param locator     locator of the elements
     * @param count       expected count
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the count is not reached within the explicit wait
     */
    public void waitForElementCount(By locator, int count, String elementName) {
        perform("wait for " + count + " elements of", target(locator, elementName).describe(),
                () -> newWait().until(ExpectedConditions.numberOfElementsToBe(locator, count)), null);
    }

    /**
     * Waits until the URL contains the text.
     *
     * @param text expected URL part
     * @throws FrameworkException if the URL does not match within the explicit wait
     */
    public void waitForUrlContains(String text) {
        perform("wait for URL to contain", "'" + text + "'", () -> newWait().until(ExpectedConditions.urlContains(text)), null);
    }

    /**
     * Waits until the page title contains the text.
     *
     * @param text expected title part
     * @throws FrameworkException if the title does not match within the explicit wait
     */
    public void waitForTitleContains(String text) {
        perform("wait for title to contain", "'" + text + "'", () -> newWait().until(ExpectedConditions.titleContains(text)), null);
    }

    /**
     * Waits until {@code document.readyState} is {@code complete}.
     *
     * @throws FrameworkException if the page does not load within the explicit wait
     */
    public void waitForPageLoad() {
        perform("wait for", "page load", () -> newWait().until(d ->
                "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState"))), null);
    }

    // =====================================================================
    // Navigation and browser storage
    // =====================================================================

    /**
     * Opens a URL and waits for the page to load.
     *
     * @param url URL to open
     * @throws FrameworkException if the page cannot be opened
     */
    public void openUrl(String url) {
        perform("open URL", url, () -> {
            driver.get(url);
            return null;
        }, r -> "Opened URL " + url);
        waitForPageLoad();
    }

    /** Reloads the current page and waits for it to load. */
    public void refresh() {
        perform("refresh", "page", () -> {
            driver.navigate().refresh();
            return null;
        }, r -> "Page refreshed");
        waitForPageLoad();
    }

    /** Goes back in browser history. */
    public void navigateBack() {
        perform("navigate", "back", () -> {
            driver.navigate().back();
            return null;
        }, r -> "Navigated back");
    }

    /** @return current page title */
    public String getTitle() {
        return perform("get", "page title", driver::getTitle, t -> "Page title is '" + t + "'");
    }

    /** @return current URL */
    public String getCurrentUrl() {
        return perform("get", "current URL", driver::getCurrentUrl, u -> "Current URL is " + u);
    }

    /**
     * Reads a value from the browser's localStorage.
     *
     * @param key storage key
     * @return stored value, or null
     * @throws FrameworkException if the script fails
     */
    public String getLocalStorageItem(String key) {
        return perform("read localStorage", "'" + key + "'",
                () -> (String) js().executeScript("return window.localStorage.getItem(arguments[0]);", key),
                v -> "localStorage '" + key + "' = " + v);
    }

    /**
     * Clears the browser's localStorage.
     *
     * @throws FrameworkException if the script fails
     */
    public void clearLocalStorage() {
        perform("clear", "localStorage", () -> js().executeScript("window.localStorage.clear();"), r -> "localStorage cleared");
    }

    // =====================================================================
    // Viewport, console and timing
    // =====================================================================

    /**
     * Sets the page viewport size. Chrome/Edge use device emulation (works headed, below the minimum
     * window width); other browsers resize the window.
     * <p>Example: {@code setViewportSize(375, 812, true)} for a phone.</p>
     *
     * @param width  viewport width in CSS pixels
     * @param height viewport height in CSS pixels
     * @param mobile true to emulate a mobile/touch device (Chromium only)
     * @throws FrameworkException if the size cannot be applied
     */
    public void setViewportSize(int width, int height, boolean mobile) {
        perform("set viewport to", width + "x" + height, () -> {
            if (driver instanceof org.openqa.selenium.chromium.HasCdp cdp) {
                cdp.executeCdpCommand("Emulation.setDeviceMetricsOverride",
                        Map.of("width", width, "height", height, "deviceScaleFactor", 1, "mobile", mobile));
            } else {
                driver.manage().window().setSize(new org.openqa.selenium.Dimension(width, height));
            }
            return null;
        }, r -> "Viewport set to " + width + "x" + height);
    }

    /**
     * Checks if the page is wider than the viewport (a horizontal scrollbar would appear).
     *
     * @return true when the page scrolls horizontally
     * @throws FrameworkException if the script fails
     */
    public boolean hasHorizontalScroll() {
        return perform("check", "horizontal scroll", () -> (Boolean) js().executeScript(
                        "return document.documentElement.scrollWidth > document.documentElement.clientWidth;"),
                v -> "Horizontal scroll present: " + v);
    }

    /**
     * Checks that every matching element is displayed and fully inside the viewport width.
     *
     * @param locator     locator of the elements
     * @param elementName readable name used in logs and report
     * @return true when all elements fit horizontally
     * @throws FrameworkException if no element appears within the explicit wait
     */
    public boolean isWithinViewportWidth(By locator, String elementName) {
        return perform("check viewport fit of", target(locator, elementName).describe(), () -> {
            List<WebElement> elements = newWait().until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
            for (WebElement e : elements) {
                Boolean fits = (Boolean) js().executeScript(
                        "const r=arguments[0].getBoundingClientRect();"
                                + "return r.width>0 && r.left>=0 && r.right<=document.documentElement.clientWidth+1;", e);
                if (!Boolean.TRUE.equals(fits)) {
                    return false;
                }
            }
            return true;
        }, v -> elementName + " fit the viewport width: " + v);
    }

    /** @return true when the browser exposes console logs to Selenium (Chrome, Edge) */
    public boolean supportsBrowserLogs() {
        try {
            return driver.manage().logs().getAvailableLogTypes().contains(org.openqa.selenium.logging.LogType.BROWSER);
        } catch (Exception e) {
            log.debug("Browser logs not supported: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Returns the browser console errors (SEVERE) logged since the last call.
     *
     * @return error messages, empty when none
     * @throws FrameworkException if the browser does not expose console logs (e.g. Firefox)
     */
    public List<String> getBrowserConsoleErrors() {
        return perform("read", "browser console errors", () -> driver.manage().logs()
                        .get(org.openqa.selenium.logging.LogType.BROWSER).getAll().stream()
                        .filter(e -> e.getLevel().intValue() >= java.util.logging.Level.SEVERE.intValue())
                        .map(org.openqa.selenium.logging.LogEntry::getMessage).toList(),
                list -> "Browser console errors: " + list.size());
    }

    /**
     * Returns milliseconds since the current page started loading (Navigation Timing API).
     * Call it right after the page content is shown to get the visible load time.
     *
     * @return elapsed time in milliseconds
     * @throws FrameworkException if the script fails
     */
    public long getTimeSinceNavigationStartMs() {
        return perform("read", "page timing", () -> ((Number) js().executeScript("return Math.round(performance.now());")).longValue(),
                ms -> "Time since navigation start: " + ms + " ms");
    }

    // =====================================================================
    // Lists
    // =====================================================================

    /**
     * Returns all elements for a locator, waiting until at least one is present.
     *
     * @param locator     locator of the elements
     * @param elementName readable name used in logs and report
     * @return matching elements
     * @throws FrameworkException if none appear within the explicit wait
     */
    public List<WebElement> getElements(By locator, String elementName) {
        return perform("find elements", target(locator, elementName).describe(),
                () -> newWait().until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator)),
                list -> "Found " + list.size() + " " + elementName);
    }

    /**
     * Returns how many elements match a locator right now (no waiting, 0 when none).
     *
     * @param locator     locator of the elements
     * @param elementName readable name used in logs and report
     * @return number of matching elements
     */
    public int getElementCount(By locator, String elementName) {
        return perform("count", target(locator, elementName).describe(), () -> driver.findElements(locator).size(),
                c -> "Count of " + elementName + ": " + c);
    }

    /**
     * Returns the visible text of every matching element.
     *
     * @param locator     locator of the elements
     * @param elementName readable name used in logs and report
     * @return list of trimmed texts
     * @throws FrameworkException if none appear within the explicit wait
     */
    public List<String> getTexts(By locator, String elementName) {
        return perform("get texts of", target(locator, elementName).describe(), () ->
                        newWait().until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator))
                                .stream().map(e -> e.getText().trim()).toList(),
                list -> "Texts of " + elementName + ": " + list);
    }

    /**
     * Clicks the element in a list whose text equals the value (case-insensitive, trimmed).
     *
     * @param locator     locator of the list items
     * @param text        visible text to match
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if no item has that text
     */
    public void clickFromListByText(By locator, String text, String elementName) {
        perform("click '" + text + "' in", target(locator, elementName).describe(), () -> {
            List<WebElement> items = newWait().until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator));
            WebElement match = items.stream().filter(e -> e.getText().trim().equalsIgnoreCase(text.trim())).findFirst()
                    .orElseThrow(() -> new FrameworkException("No item with text '" + text + "' in " + elementName
                            + ". Available: " + items.stream().map(e -> e.getText().trim()).toList()));
            highlightElement(match);
            newWait().until(ExpectedConditions.elementToBeClickable(match)).click();
            return null;
        }, r -> "Clicked '" + text + "' in " + elementName);
    }

    /**
     * Clicks the element at a position in a list.
     *
     * @param locator     locator of the list items
     * @param position    item position (1-based)
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the position does not exist
     */
    public void clickFromListByIndex(By locator, int position, String elementName) {
        perform("click item #" + position + " in", target(locator, elementName).describe(), () -> {
            List<WebElement> items = newWait().until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator));
            if (position < 1 || position > items.size()) {
                throw new FrameworkException("Position " + position + " out of range (1-" + items.size() + ") in " + elementName);
            }
            WebElement item = highlightElement(items.get(position - 1));
            newWait().until(ExpectedConditions.elementToBeClickable(item)).click();
            return null;
        }, r -> "Clicked item #" + position + " in " + elementName);
    }

    /**
     * Checks if any element in a list has the text (case-insensitive, trimmed).
     *
     * @param locator     locator of the list items
     * @param text        text to look for
     * @param elementName readable name used in logs and report
     * @return true when found
     * @throws FrameworkException if the list does not appear within the explicit wait
     */
    public boolean listContainsText(By locator, String text, String elementName) {
        return perform("search '" + text + "' in", target(locator, elementName).describe(), () ->
                        newWait().until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator)).stream()
                                .anyMatch(e -> e.getText().trim().equalsIgnoreCase(text.trim())),
                found -> elementName + (found ? " contains '" : " does not contain '") + text + "'");
    }

    /**
     * Checks if the texts of a list are sorted (case-insensitive).
     *
     * @param locator     locator of the list items
     * @param ascending   true for A-Z, false for Z-A
     * @param elementName readable name used in logs and report
     * @return true when sorted
     * @throws FrameworkException if the list does not appear within the explicit wait
     */
    public boolean isListSorted(By locator, boolean ascending, String elementName) {
        List<String> texts = getTexts(locator, elementName);
        boolean sorted = isSorted(texts, ascending);
        log.info("{} sorted {}: {}", elementName, ascending ? "ascending" : "descending", sorted);
        return sorted;
    }

    /**
     * Checks if a list of strings is sorted (case-insensitive).
     *
     * @param values    values to check
     * @param ascending true for A-Z, false for Z-A
     * @return true when sorted
     */
    public static boolean isSorted(List<String> values, boolean ascending) {
        Comparator<String> cmp = String.CASE_INSENSITIVE_ORDER;
        if (!ascending) {
            cmp = cmp.reversed();
        }
        for (int i = 1; i < values.size(); i++) {
            if (cmp.compare(values.get(i - 1), values.get(i)) > 0) {
                return false;
            }
        }
        return true;
    }

    // =====================================================================
    // Web tables (rows/columns are 1-based)
    // =====================================================================

    // body rows of a table (tbody rows, or rows with td when there is no tbody)
    private static List<WebElement> tableRows(WebElement table) {
        List<WebElement> rows = table.findElements(By.xpath("./tbody/tr"));
        return rows.isEmpty() ? table.findElements(By.xpath("./tr[td]")) : rows;
    }

    // cells (td or th) of one row
    private static List<WebElement> rowCells(WebElement row) {
        return row.findElements(By.xpath("./td|./th"));
    }

    // header texts from thead, or from a first row made of th cells
    private static List<String> tableHeaderTexts(WebElement table) {
        List<WebElement> headers = table.findElements(By.xpath("./thead/tr[1]/th|./thead/tr[1]/td"));
        if (headers.isEmpty()) {
            headers = table.findElements(By.xpath("(./tbody/tr|./tr)[1]/th"));
        }
        return headers.stream().map(h -> h.getText().trim()).toList();
    }

    // 1-based column position of a header name
    private static int columnPosition(WebElement table, String header) {
        List<String> headers = tableHeaderTexts(table);
        for (int i = 0; i < headers.size(); i++) {
            if (headers.get(i).equalsIgnoreCase(header.trim())) {
                return i + 1;
            }
        }
        throw new FrameworkException("Column '" + header + "' not found. Headers: " + headers);
    }

    // 1-based index of the first row containing the text, or -1
    private static int rowIndexContaining(WebElement table, String text) {
        List<WebElement> rows = tableRows(table);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getText().contains(text)) {
                return i + 1;
            }
        }
        return -1;
    }

    // text of a cell by 1-based row and column
    private static String cellText(WebElement table, int row, int col) {
        List<WebElement> rows = tableRows(table);
        if (row < 1 || row > rows.size()) {
            throw new FrameworkException("Row " + row + " out of range (1-" + rows.size() + ")");
        }
        List<WebElement> cells = rowCells(rows.get(row - 1));
        if (col < 1 || col > cells.size()) {
            throw new FrameworkException("Column " + col + " out of range (1-" + cells.size() + ")");
        }
        return cells.get(col - 1).getText().trim();
    }

    /**
     * Returns the number of body rows of a table.
     *
     * @param table     locator of the {@code table}
     * @param tableName readable name used in logs and report
     * @return row count (header excluded)
     * @throws FrameworkException if the table is not visible within the explicit wait
     */
    public int getTableRowCount(By table, String tableName) {
        return perform("count rows of", target(table, tableName), WaitCondition.VISIBLE, t -> tableRows(t).size(),
                c -> tableName + " has " + c + " rows");
    }

    /**
     * Returns the number of columns of a table (from the header, or the first row).
     *
     * @param table     locator of the {@code table}
     * @param tableName readable name used in logs and report
     * @return column count
     * @throws FrameworkException if the table is not visible within the explicit wait
     */
    public int getTableColumnCount(By table, String tableName) {
        return perform("count columns of", target(table, tableName), WaitCondition.VISIBLE, t -> {
            List<String> headers = tableHeaderTexts(t);
            if (!headers.isEmpty()) {
                return headers.size();
            }
            List<WebElement> rows = tableRows(t);
            return rows.isEmpty() ? 0 : rowCells(rows.getFirst()).size();
        }, c -> tableName + " has " + c + " columns");
    }

    /**
     * Returns all column header texts.
     *
     * @param table     locator of the {@code table}
     * @param tableName readable name used in logs and report
     * @return header texts
     * @throws FrameworkException if the table is not visible within the explicit wait
     */
    public List<String> getTableHeaders(By table, String tableName) {
        return perform("get headers of", target(table, tableName), WaitCondition.VISIBLE, WebDriverUtils::tableHeaderTexts,
                h -> tableName + " headers: " + h);
    }

    /**
     * Returns the text of a cell by row and column position.
     * <p>Example: {@code getCellText(usersTable, 2, 3, "Users table")} reads row 2, column 3.</p>
     *
     * @param table     locator of the {@code table}
     * @param row       row position (1-based, header excluded)
     * @param column    column position (1-based)
     * @param tableName readable name used in logs and report
     * @return cell text
     * @throws FrameworkException if the table or cell does not exist
     */
    public String getCellText(By table, int row, int column, String tableName) {
        return perform("read cell [" + row + "," + column + "] of", target(table, tableName), WaitCondition.VISIBLE,
                t -> cellText(t, row, column), v -> tableName + " cell [" + row + "," + column + "] = '" + v + "'");
    }

    /**
     * Returns the text of a cell by row position and column header name.
     * <p>Example: {@code getCellText(usersTable, 1, "Email", "Users table")}</p>
     *
     * @param table      locator of the {@code table}
     * @param row        row position (1-based, header excluded)
     * @param headerName column header text (case-insensitive)
     * @param tableName  readable name used in logs and report
     * @return cell text
     * @throws FrameworkException if the table, column or row does not exist
     */
    public String getCellText(By table, int row, String headerName, String tableName) {
        return perform("read cell [" + row + ",'" + headerName + "'] of", target(table, tableName), WaitCondition.VISIBLE,
                t -> cellText(t, row, columnPosition(t, headerName)),
                v -> tableName + " cell [" + row + ",'" + headerName + "'] = '" + v + "'");
    }

    /**
     * Returns all cell texts of one row.
     *
     * @param table     locator of the {@code table}
     * @param row       row position (1-based, header excluded)
     * @param tableName readable name used in logs and report
     * @return cell texts of the row
     * @throws FrameworkException if the table or row does not exist
     */
    public List<String> getRowTexts(By table, int row, String tableName) {
        return perform("read row " + row + " of", target(table, tableName), WaitCondition.VISIBLE, t -> {
            List<WebElement> rows = tableRows(t);
            if (row < 1 || row > rows.size()) {
                throw new FrameworkException("Row " + row + " out of range (1-" + rows.size() + ")");
            }
            return rowCells(rows.get(row - 1)).stream().map(c -> c.getText().trim()).toList();
        }, v -> tableName + " row " + row + ": " + v);
    }

    /**
     * Returns all cell texts of one column.
     *
     * @param table     locator of the {@code table}
     * @param column    column position (1-based)
     * @param tableName readable name used in logs and report
     * @return cell texts of the column (header excluded)
     * @throws FrameworkException if the table does not exist
     */
    public List<String> getColumnTexts(By table, int column, String tableName) {
        return perform("read column " + column + " of", target(table, tableName), WaitCondition.VISIBLE,
                t -> columnTexts(t, column), v -> tableName + " column " + column + ": " + v);
    }

    /**
     * Returns all cell texts of the column with the header name.
     *
     * @param table      locator of the {@code table}
     * @param headerName column header text (case-insensitive)
     * @param tableName  readable name used in logs and report
     * @return cell texts of the column (header excluded)
     * @throws FrameworkException if the table or column does not exist
     */
    public List<String> getColumnTexts(By table, String headerName, String tableName) {
        return perform("read column '" + headerName + "' of", target(table, tableName), WaitCondition.VISIBLE,
                t -> columnTexts(t, columnPosition(t, headerName)), v -> tableName + " column '" + headerName + "': " + v);
    }

    // texts of a 1-based column across all body rows
    private static List<String> columnTexts(WebElement table, int column) {
        List<String> values = new ArrayList<>();
        for (WebElement row : tableRows(table)) {
            List<WebElement> cells = rowCells(row);
            values.add(column <= cells.size() ? cells.get(column - 1).getText().trim() : "");
        }
        return values;
    }

    /**
     * Returns the position of the first row containing the text.
     *
     * @param table     locator of the {@code table}
     * @param text      text to find in the row
     * @param tableName readable name used in logs and report
     * @return row position (1-based), or -1 when not found
     * @throws FrameworkException if the table is not visible within the explicit wait
     */
    public int findRowIndex(By table, String text, String tableName) {
        return perform("find row with '" + text + "' in", target(table, tableName), WaitCondition.VISIBLE,
                t -> rowIndexContaining(t, text), i -> "Row with '" + text + "' in " + tableName + ": " + i);
    }

    /**
     * Clicks a link/button/checkbox inside the first row that contains the text.
     * <p>Example: {@code clickInRow(usersTable, "sandy@test.com", By.cssSelector("button.delete"), "Delete button", "Users table")}</p>
     *
     * @param table       locator of the {@code table}
     * @param rowText     text that identifies the row
     * @param inner       locator of the element inside the row (relative)
     * @param elementName readable name of the inner element
     * @param tableName   readable name used in logs and report
     * @throws FrameworkException if the row or inner element is not found
     */
    public void clickInRow(By table, String rowText, By inner, String elementName, String tableName) {
        perform("click " + elementName + " in row '" + rowText + "' of", target(table, tableName), WaitCondition.VISIBLE, t -> {
            WebElement row = tableRows(t).stream().filter(r -> r.getText().contains(rowText)).findFirst()
                    .orElseThrow(() -> new FrameworkException("No row containing '" + rowText + "' in " + tableName));
            WebElement el = highlightElement(row.findElement(inner));
            newWait().until(ExpectedConditions.elementToBeClickable(el)).click();
            return null;
        }, r -> "Clicked " + elementName + " in row '" + rowText + "' of " + tableName);
    }

    /**
     * Returns the whole table as a list of rows (header name to cell text).
     * <p>Example: {@code getTableData(usersTable, "Users").get(0).get("Email")}</p>
     *
     * @param table     locator of the {@code table}
     * @param tableName readable name used in logs and report
     * @return one map per row, in column order
     * @throws FrameworkException if the table is not visible within the explicit wait
     */
    public List<Map<String, String>> getTableData(By table, String tableName) {
        return perform("read all data of", target(table, tableName), WaitCondition.VISIBLE, t -> {
            List<String> headers = tableHeaderTexts(t);
            List<Map<String, String>> data = new ArrayList<>();
            for (WebElement row : tableRows(t)) {
                List<WebElement> cells = rowCells(row);
                if (!headers.isEmpty() && cells.stream().allMatch(c -> "th".equalsIgnoreCase(c.getTagName()))) {
                    continue; // header row inside tbody
                }
                Map<String, String> map = new LinkedHashMap<>();
                for (int i = 0; i < cells.size(); i++) {
                    String key = i < headers.size() ? headers.get(i) : "Column" + (i + 1);
                    map.put(key, cells.get(i).getText().trim());
                }
                data.add(map);
            }
            return data;
        }, d -> "Read " + d.size() + " rows from " + tableName);
    }

    /**
     * Goes through table pages (clicking Next) until a row with the text is found.
     * <p>Example: {@code findRowWithPagination(ordersTable, "ORD-1042", By.id("next"), 10, "Orders table")}</p>
     *
     * @param table      locator of the {@code table}
     * @param text       text to find
     * @param nextButton locator of the Next page button
     * @param maxPages   maximum pages to check
     * @param tableName  readable name used in logs and report
     * @return row position (1-based) on the page where it was found, or -1
     * @throws FrameworkException if the table is not visible within the explicit wait
     */
    public int findRowWithPagination(By table, String text, By nextButton, int maxPages, String tableName) {
        return perform("find '" + text + "' across pages of", target(table, tableName).describe(), () -> {
            for (int page = 1; page <= maxPages; page++) {
                WebElement t = waitFor(target(table, tableName), WaitCondition.VISIBLE);
                int index = rowIndexContaining(t, text);
                log.debug("Page {} of {}: row index {}", page, tableName, index);
                if (index > 0) {
                    return index;
                }
                List<WebElement> next = driver.findElements(nextButton);
                if (next.isEmpty() || !isClickableNext(next.getFirst())) {
                    break;
                }
                List<WebElement> rows = tableRows(t);
                highlightElement(next.getFirst()).click();
                if (!rows.isEmpty()) {
                    try {
                        newWait().until(ExpectedConditions.stalenessOf(rows.getFirst()));
                    } catch (TimeoutException e) {
                        log.debug("Table did not refresh after Next; continuing");
                    }
                }
            }
            return -1;
        }, i -> i > 0 ? "Found '" + text + "' in " + tableName + " at row " + i : "'" + text + "' not found in " + tableName);
    }

    // true when a Next button is enabled and not marked disabled
    private static boolean isClickableNext(WebElement next) {
        String cls = String.valueOf(next.getDomAttribute("class")).toLowerCase(Locale.ROOT);
        return next.isDisplayed() && next.isEnabled()
                && !"true".equals(next.getDomAttribute("aria-disabled")) && !cls.contains("disabled");
    }

    // "hover over" -> "Hover over"
    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
