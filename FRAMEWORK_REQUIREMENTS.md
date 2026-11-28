# Selenium Automation Framework – Requirements

Build a test automation framework in this Maven project to automate my **QA Interview Prep app** (`qa-interview-prep`).

## Project setup (already done)
- Build tool: Maven
- Java: JDK 25 (Eclipse Temurin)
- GroupId: `org.sandyrl9372`
- ArtifactId: `qa-interview-prep-automation`
- Selenium and TestNG dependencies are already in `pom.xml`

## Tech stack
- Selenium WebDriver + Java + TestNG + Maven
- Log4j2 for logging
- Extent Reports for HTML reporting
- Java Faker + Apache Commons Lang for random test data
- Jackson (jackson-databind) for reading JSON files

Add any missing dependencies to `pom.xml` (latest stable versions) and set the compiler release to 25.

## Framework type
Hybrid driven framework (data driven + Page Object Model).

## Configuration
All settings live in `src/test/resources/config/config.properties`. Use **exactly these key names**:

```properties
# ---------- Environment ----------
env=qa                                  # local | qa

# ---------- Browser ----------
browser=chrome                          # chrome | firefox | edge
headless=false
browser.maximize=true
browser.window.size=1920x1080           # used when headless=true
browser.incognito=false
remote.enabled=false                    # true = run on Selenium Grid
remote.grid.url=http://localhost:4444

# ---------- Waits (seconds) ----------
implicit.wait=0                         # keep 0; framework uses explicit waits only
explicit.wait=15
page.load.timeout=30
script.timeout=30
polling.interval.ms=500

# ---------- Element highlight ----------
highlight.element=true
highlight.color=red
highlight.duration.ms=300

# ---------- Retry ----------
retry.enabled=true
retry.count=1

# ---------- Parallel execution ----------
parallel.enabled=true
parallel.mode=methods                   # methods | classes | tests
parallel.thread.count=3
dataprovider.parallel=false
dataprovider.thread.count=3

# ---------- Paths ----------
testdata.dir=src/test/resources/testdata
reports.dir=reports
logs.dir=logs
download.dir=downloads
upload.dir=src/test/resources/uploads   # files used in file-upload tests

# ---------- Extent report ----------
report.enabled=true
report.name=QA Interview Prep Automation
report.title=Test Execution Report
report.theme=DARK                       # STANDARD | DARK
report.timestamp.format=dd-MM-yyyy_HH-mm-ss
report.keep.last=10                     # delete older report folders, 0 = keep all

# ---------- PDF report ----------
report.pdf.enabled=true

# ---------- Screenshots ----------
screenshot.on=HARD_FAIL                 # HARD_FAIL, SOFT_FAIL, ASSERT_PASS, TEST_PASS_END, CHECKPOINT, ALL, NONE

# ---------- Logging ----------
log.level=INFO                          # DEBUG | INFO | WARN | ERROR
```

Rules:
- Every key can be overridden from the command line, e.g. `mvn test -Denv=local -Dbrowser=firefox -Dheadless=true -Dparallel.thread.count=5`
- `ConfigManager` has a typed getter for each key (e.g. `getExplicitWait()`, `isParallelEnabled()`), with sensible defaults if a key is missing
- Parallel settings are applied to the TestNG suite at runtime (via a suite listener / `IAlterSuiteListener`), so `testng.xml` does not need editing; when `parallel.enabled=false` tests run one by one
- `dataprovider.parallel` and `dataprovider.thread.count` control whether DataProvider rows run in parallel
- `upload.dir` holds sample files for upload tests; `WebDriverUtils` has an `uploadFile(element, fileName)` method that builds the full path from `upload.dir` (works in headless and Grid runs)
- `report.enabled=false` skips the Extent HTML report (logs still run)

## Test data (JSON)
- `src/test/resources/testdata/env_data.json` – per environment: URL, default username, default password
- Separate JSON files for other test data (one file per feature/page)
- Each test data record has a `"run": "Y"/"N"` field; records with `"N"` are skipped
- A `JsonDataReader` utility reads JSON into Maps or POJOs
- Data passed to tests through TestNG DataProviders

## Utilities
1. **BrowserFactory**
   - Launches Chrome, Firefox or Edge, headed or headless
   - Thread-safe driver (ThreadLocal `DriverManager`) for parallel execution
   - Optional Selenium Grid support
2. **WebDriverUtils**
   - Constructor sets default explicit wait and element highlight from config; second constructor for custom values
   - Common WebElement methods: click, type, clear, getText, select dropdown, hover, JS click, scroll, alerts, windows/tabs, frames, waits
   - Every method: wait → highlight → act → log (Log4j + Extent) → on failure throw a clear `FrameworkException`
   - Methods accept both `By` and `WebElement`, plus a readable element name for logs
   - **Common `perform` method:** one private generic method (e.g. `perform(String actionName, Supplier<T> action)`) that every public action (click, type, getText, select, etc.) goes through. It handles the wait, highlight, logging, retry on stale element and exception handling in one place, so public methods stay short
   - **Private helper sub-methods** used by `perform` and the public methods, e.g. `waitFor(...)`, `highlightElement(...)`, `resolveElement(By/WebElement)`, `logPass(...)`, `logFail(...)`, `handleException(...)`
   - **List methods:**
     - Get all elements / count of elements for a locator
     - Get text of all elements as `List<String>`
     - Click an element from a list by visible text or index
     - Check if a list contains a text
     - Get all dropdown options / selected options as text
     - Check if a list is sorted (ascending / descending)
   - **Web table methods:**
     - Get row count and column count
     - Get all column headers
     - Get cell text by row and column index
     - Get cell text by row index and column header name
     - Get a full row or full column as a list
     - Find the row index that contains a given text
     - Click a link/button/checkbox inside a row matched by text
     - Get the whole table as `List<Map<String, String>>` (header → value)
     - Support pagination (go to next page until a value is found)
3. **CommonUtils**
   - Current date / specific date in any format, date conversions
   - Random data using Faker and Commons Lang (names, emails, numbers, strings)
4. **AssertionUtils**
   - Hard and soft assertions with a custom message
   - Logged to Log4j and Extent, screenshot on failure
   - Soft assertions checked automatically after each test
5. **ScreenshotUtils** – file and Base64 screenshots

## Helper classes
- `FrameworkConstants` – paths and fixed values
- `ConfigManager` – reads config.properties (singleton, supports `-D` overrides)
- `EnvDataManager` – reads env_data.json for the selected environment
- `BasePage` – parent of all pages, initialises `@FindBy` elements with PageFactory, gives each page `WebDriverUtils`
- `PageObjectManager` – creates and returns page objects
- `BaseTest` – launches the browser and opens the env URL before each test, quits after

## Logging
- Log4j2 with a **new log file per execution**: `logs/automation_<timestamp>.log`
- Test name on every log line
- Log level controlled by `log.level` in config; output goes to both console and file

### Logging in every class (for easy debugging)
**Every** utility, helper, manager, base, page and listener class must have its own Log4j2 logger (`LogManager.getLogger(ClassName.class)`) and log what it does, so any failure can be traced from the log file alone:
- **INFO** – key steps: config loaded (env, browser, headless), browser launched/closed, URL opened, each element action with its readable name and value (e.g. `Typed 'sandy' into Username field`), test start/end with status, report and PDF paths
- **DEBUG** – details useful while debugging: locator used, wait time applied, JSON file and record being read, DataProvider row values, screenshot path, retry attempt number, thread name in parallel runs
- **WARN** – recoverable issues: missing config key (with the default used), stale element retry, skipped test data (`run=N`), invalid `screenshot.on` value, PDF generation problem
- **ERROR** – failures with the full exception: element not found/timeout (with locator and wait time), assertion failure (expected vs actual), driver launch failure, file not found
- Never log passwords or secrets in plain text (mask them, e.g. `****`)
- Log messages should be short and clear, not duplicated in nested calls (the common `perform` method logs once per action)

## Reporting
- Extent Reports in a **new folder per execution**: `reports/Report_<timestamp>/`
- Screenshots attached according to the `screenshot.on` setting (see "Screenshot options")
- TestNG listener to start/end tests in the report, plus a retry analyzer

### PDF report
- Also generate a **PDF report** at the end of every run, saved in the same folder: `reports/Report_<timestamp>/TestReport_<timestamp>.pdf`
- Controlled from config: `report.pdf.enabled=true/false`
- Built in an `onFinish` / `IReporter` hook using a PDF library (e.g. OpenPDF); add the dependency to `pom.xml`
- PDF contents:
  - Header: project name, environment, browser, OS, Java version, start/end time, total duration
  - Summary: total / passed / failed / skipped counts and pass percentage
  - Table of all test cases: name, class, status (colour coded), duration, retry count
  - For failed tests: error message, short stack trace, and the failure screenshot
  - Screenshots taken by the `screenshot.on` settings included under their test case
- PDF generation must never fail the test run; errors are logged as warnings

## Screenshot options
Screenshots are controlled from `config.properties` (overridable with `-D`). One key takes a comma-separated list, so options can be combined:

```properties
# Options: HARD_FAIL, SOFT_FAIL, ASSERT_PASS, TEST_PASS_END, CHECKPOINT, ALL, NONE
screenshot.on=HARD_FAIL,CHECKPOINT
```

| Option | When the screenshot is taken |
|---|---|
| `HARD_FAIL` | Only when a hard assertion fails (or the test fails with an exception) |
| `SOFT_FAIL` | Every time a soft assertion fails |
| `ASSERT_PASS` | Every time an assertion (soft or hard) passes |
| `TEST_PASS_END` | Once at the end of every passed test case |
| `CHECKPOINT` | Wherever I call `ScreenshotUtils.checkpoint("step name")` in a test or page |
| `ALL` | All of the above |
| `NONE` | No screenshots |

Examples:
- Only on failure: `screenshot.on=HARD_FAIL`
- Every soft or hard failure: `screenshot.on=HARD_FAIL,SOFT_FAIL`
- Failures plus proof of pass at the end: `screenshot.on=HARD_FAIL,SOFT_FAIL,TEST_PASS_END`
- Full evidence: `screenshot.on=ALL`

Rules:
- `AssertionUtils` checks the config after each assertion and takes a screenshot if that event is enabled
- The TestNG listener handles `HARD_FAIL` (test failure) and `TEST_PASS_END`
- `checkpoint("name")` does nothing when `CHECKPOINT` is not enabled, so checkpoints can stay in the code
- Every screenshot is attached to the Extent report at the right step, with a label (step name / assertion message), and saved in `reports/Report_<timestamp>/screenshots/`
- Screenshot file names include test name, event type and timestamp
- Invalid values in config are logged as a warning and fall back to `HARD_FAIL`

## TestNG suites
- `testng.xml` – parallel by method
- `testng-crossbrowser.xml` – Chrome and Firefox in parallel

## Pages and tests for my app
- **Application URLs:**
  - `local` – http://localhost:5173 (app running on my machine with Vite)
  - `qa` – https://qa-interview-prep-pink.vercel.app (deployed on Vercel)
- Add both environments to `env_data.json`; `env=qa` is the default in config, and `-Denv=local` runs against the local app
- Open the app, explore its screens and main flows, then create page objects and tests for them. **Ask me for login details (if needed) and confirm the list of screens/flows before writing tests.**

## Other
- Clean package structure under `org.sandyrl9372`
- **JavaDocs** on every class and every public utility method – short and useful, not too long:
  - Class: 1–2 lines on what the class is for
  - Method: one line on what it does, `@param` for each parameter, `@return` when it returns something, `@throws` for the framework exception it can throw
  - Add a one-line `Example:` only where usage is not obvious (e.g. web table, screenshot checkpoint, JSON reader)
  - Private helper methods get a single-line comment instead of a full JavaDoc
  - Example of the expected style:
    ```java
    /**
     * Clicks the element after waiting for it to be clickable.
     *
     * @param locator     locator of the element
     * @param elementName readable name used in logs and report
     * @throws FrameworkException if the element is not clickable within the explicit wait
     */
    public void click(By locator, String elementName) { ... }
    ```
- A `README.md` explaining how to run tests and how to add a new page and test
- After building, run `mvn clean test` and fix any compile errors
