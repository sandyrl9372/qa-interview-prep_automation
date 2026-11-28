# QA Interview Prep – Selenium Automation Framework

Hybrid (data-driven + Page Object Model) framework for the **QA Interview Prep** app,
built with Selenium 4, Java 25, TestNG, Maven, Log4j2, Extent Reports and OpenPDF.

| Environment | URL |
|---|---|
| `qa` (default) | https://qa-interview-prep-pink.vercel.app |
| `local` | http://localhost:5173 (Vite dev server) |

## Requirements
- JDK 25, Maven 3.9+
- Chrome, Firefox and/or Edge installed (Selenium Manager downloads the drivers automatically)

## Running tests

```bash
mvn clean test                                        # testng.xml, settings from config.properties
mvn clean test -Dheadless=true                        # no browser window
mvn clean test -Denv=local                            # run against the local app
mvn clean test -Dbrowser=firefox -Dparallel.thread.count=5
mvn clean test -Dparallel.enabled=false               # one test at a time
mvn clean test -Dscreenshot.on=HARD_FAIL,SOFT_FAIL,TEST_PASS_END
mvn clean test -DsuiteXmlFile=testng-crossbrowser.xml # Chrome + Firefox in parallel
mvn clean test -Dgroups=smoke                         # only tests in the "smoke" group (TC_041/TC_042: add -Denv=local / -Denv=qa)
mvn clean test -DexcludedGroups=                      # also run "known-defect" tests (skipped by default)
mvn clean test -Dtest=ResultsTest                     # one class
mvn clean test -Dremote.enabled=true -Dremote.grid.url=http://localhost:4444   # Selenium Grid
```

Any key in `src/test/resources/config/config.properties` can be overridden with `-Dkey=value`.

## CI (GitHub Actions)
`.github/workflows/tests.yml` runs `testng.xml` headless against `qa` on **Chrome, Firefox and Edge**
(three parallel jobs) on every push and pull request. A failure in one browser does not stop the others.
Each browser's Extent report, PDF, screenshots and log are uploaded as the **test-report-&lt;browser&gt;-&lt;run&gt;**
artifact (download it from the run's Summary page). Use **Actions → UI Tests → Run workflow** to run
one browser only, or a group (e.g. `smoke`).

## Output
| What | Where |
|---|---|
| Log file (new per run) | `reports/Report_<timestamp>/automation_<timestamp>.log` (also copied to `logs/`) |
| Extent HTML report | `reports/Report_<timestamp>/ExtentReport.html` |
| PDF report | `reports/Report_<timestamp>/TestReport_<timestamp>.pdf` |
| Screenshots | `reports/Report_<timestamp>/screenshots/` |

Only the newest `report.keep.last` report folders are kept (0 = keep all).

### Screenshots (`screenshot.on`, comma separated)
`HARD_FAIL` (test failure), `SOFT_FAIL`, `ASSERT_PASS`, `TEST_PASS_END`, `CHECKPOINT`
(`ScreenshotUtils.checkpoint("step")` in code), `ALL`, `NONE`. Invalid values are logged and fall back to `HARD_FAIL`.

## Project structure

```
src/test/java/org/sandyrl9372
├── base/           BaseTest – launches the browser, opens the env URL, quits after each test
├── config/         ConfigManager (config.properties + -D overrides), EnvDataManager (env_data.json)
├── constants/      FrameworkConstants
├── dataproviders/  TestDataProviders – JSON-backed DataProviders (run = "N" rows skipped)
├── driver/         BrowserFactory (Chrome/Firefox/Edge, headless, Grid), DriverManager (ThreadLocal)
├── enums/          BrowserType, ScreenshotEvent, WaitCondition
├── exceptions/     FrameworkException
├── listeners/      TestListener, SuiteListener (parallel settings + reports), AnnotationTransformer, RetryAnalyzer
├── models/         POJOs for JSON test data
├── pages/          BasePage, PageObjectManager, HomePage, FlashcardPage, ResultsPage
├── reports/        ExtentManager, ExtentTestManager, ExtentLogger, PdfReportGenerator, ReportDataStore
├── tests/          HomePageTest, FlashcardTest, ProgressTest, ResultsTest, ResetProgressTest,
│                   NavigationTest, ResponsiveTest
└── utils/          WebDriverUtils, AssertionUtils, ScreenshotUtils, CommonUtils, JsonDataReader

src/test/resources
├── config/config.properties
├── testdata/       env_data.json + one JSON file per feature
├── uploads/        sample files for upload tests
├── log4j2.xml
└── META-INF/services/org.testng.ITestNGListener   (registers the listeners for every run, incl. IDE)
```

## How it works (short)
- **Listeners** are registered automatically (ServiceLoader), so `testng.xml` only lists classes.
- **Parallel**: `SuiteListener` applies `parallel.*` and `dataprovider.thread.count` at runtime;
  `AnnotationTransformer` applies `dataprovider.parallel` and adds the retry analyzer to every test.
  `testng-crossbrowser.xml` sets `suite.parallel.locked=true` to keep its own `parallel="tests"`.
- **WebDriverUtils**: every action goes through one private `perform(...)` method that waits, highlights,
  acts, logs to Log4j + Extent once, retries stale elements and throws a clear `FrameworkException`.
  List and table positions are 1-based.
- **Soft assertions** (`AssertionUtils.softAssert*`) are checked automatically after each test.
- Values typed into fields whose name contains *password*, *secret* or *token* are masked as `****`.

## Test case coverage (QAInterviewPrepTestCases.xlsx)
Each test's `description` starts with its TC ID(s), so the report shows which test case it covers.

| TC ID | Test |
|---|---|
| TC_001 | `HomePageTest.verifyAppLoads` |
| TC_002 | `HomePageTest.verifyAllTopicsListed` |
| TC_003 | `FlashcardTest.verifyTopicCardCountMatchesCounter` (all 12 topics) |
| TC_004 | `HomePageTest.verifyNoConsoleErrorsOnLoad` (Chrome/Edge; skipped on Firefox) |
| TC_005, TC_006, TC_007 | `FlashcardTest.verifyTopicOpensOnFirstCard` (all 12 topics) |
| TC_008, TC_015 | `FlashcardTest.verifyMarkingCardMovesToNext` (marking a card = "Next") |
| TC_011 | `FlashcardTest.verifyLastCardGoesToResults` |
| TC_012, TC_013 | `FlashcardTest.verifyFlipCardShowsAnswer` |
| TC_014 | `FlashcardTest.verifyFlipManyTimes` |
| TC_016 | `FlashcardTest.verifyQuestionsAndAnswersMatchData` (`questions_data.json`, 84 cards) |
| TC_017, TC_018, TC_019 | `ProgressTest.verifyMarkKnownUpdatesProgress`, `verifyMarkNeedPractice`, `verifyChangingMarkKeepsLatest` |
| TC_021 | `FlashcardTest.verifyBackToAllTopics` |
| TC_022, TC_028, TC_030, TC_031, TC_032 | `ProgressTest` (reopen, progress per mark, unmarked cards, refresh, per topic) |
| TC_023 | `NavigationTest.verifyBrowserBackReturnsToAllTopics` (**known defect**, group `known-defect`) |
| TC_024, TC_025 | `ResultsTest.verifyScoreAfterAnsweringDeck` |
| TC_026, TC_027 | `ResultsTest.verifyScorePercentage` (`score_data.json`) |
| TC_029 | `ResultsTest.verifyPracticeMissedCardsAgain`, `verifyRestartTopic` |
| TC_034 | `FlashcardTest.verifyFastRepeatedClicks` |
| TC_035 | `NavigationTest.verifyUnknownUrl` |
| TC_036, TC_037 | `ResponsiveTest.verifyLayoutFitsViewport` (`responsive_data.json`) |
| TC_038 | `testng-crossbrowser.xml` (Chrome, Firefox, Edge) |
| TC_040 | `HomePageTest.verifyPageLoadTime` (limit `maxPageLoadMs` in `home_data.json`) |
| TC_041, TC_042 | `-Dgroups=smoke -Denv=local` / `-Denv=qa` |
| TC_009, TC_010, TC_020 | Not applicable: the app has no Previous button |
| TC_033, TC_039 | Manual (visual / accessibility) |

## Adding a new page
1. Create `pages/LoginPage.java` extending `BasePage`; declare elements with `@FindBy` (or `By` constants for dynamic locators).
2. Use `utils` for every action, with a readable element name:
   ```java
   public class LoginPage extends BasePage {
       @FindBy(id = "username") private WebElement username;
       @FindBy(id = "password") private WebElement password;
       private static final By LOGIN = By.cssSelector("button[type='submit']");

       public LoginPage(WebDriver driver) { super(driver); }

       public HomePage login(String user, String pass) {
           utils.type(username, user, "Username field");
           utils.type(password, pass, "Password field");   // logged as ****
           utils.click(LOGIN, "Login button");
           return new HomePage(driver).waitUntilLoaded();
       }
   }
   ```
3. Add a getter in `PageObjectManager`.

## Adding a new test
1. Put test data in `src/test/resources/testdata/login_data.json` (a JSON array; each record has `testCaseId`, `description`, `run`).
2. Create a POJO in `models/` extending `TestDataRecord`, and a DataProvider in `TestDataProviders`:
   ```java
   @DataProvider(name = "loginData")
   public static Object[][] loginData() {
       return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("login_data.json", LoginData.class));
   }
   ```
3. Create the test class in `tests/` extending `BaseTest` and add it to `testng.xml` (and `testng-crossbrowser.xml`):
   ```java
   @Test(dataProvider = "loginData", dataProviderClass = TestDataProviders.class, groups = "smoke")
   public void verifyLogin(LoginData data) {
       HomePage home = pages().loginPage().login(data.getUsername(), data.getPassword());
       ScreenshotUtils.checkpoint("Logged in");
       AssertionUtils.assertEquals(home.getHeading(), data.getExpectedHeading(), "Heading after login");
   }
   ```
