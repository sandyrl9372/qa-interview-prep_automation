package org.sandyrl9372.dataproviders;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.models.FlashcardData;
import org.sandyrl9372.models.HomeData;
import org.sandyrl9372.models.QuestionsData;
import org.sandyrl9372.models.ResponsiveData;
import org.sandyrl9372.models.ResultsData;
import org.sandyrl9372.models.ScoreData;
import org.sandyrl9372.utils.JsonDataReader;
import org.testng.annotations.DataProvider;

/**
 * TestNG DataProviders backed by JSON files; records with {@code "run": "N"} are skipped.
 * Parallel rows are controlled by {@code dataprovider.parallel} (applied by the AnnotationTransformer).
 */
public final class TestDataProviders {

    private static final Logger log = LogManager.getLogger(TestDataProviders.class);

    private TestDataProviders() {
    }

    /** @return home screen expectations from home_data.json */
    @DataProvider(name = "homeData")
    public static Object[][] homeData() {
        log.debug("Loading DataProvider homeData");
        return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("home_data.json", HomeData.class));
    }

    /** @return per-topic flashcard data from flashcard_data.json */
    @DataProvider(name = "flashcardData")
    public static Object[][] flashcardData() {
        log.debug("Loading DataProvider flashcardData");
        return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("flashcard_data.json", FlashcardData.class));
    }

    /** @return score scenarios from results_data.json */
    @DataProvider(name = "resultsData")
    public static Object[][] resultsData() {
        log.debug("Loading DataProvider resultsData");
        return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("results_data.json", ResultsData.class));
    }

    /** @return every question and answer per topic from questions_data.json */
    @DataProvider(name = "questionsData")
    public static Object[][] questionsData() {
        log.debug("Loading DataProvider questionsData");
        return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("questions_data.json", QuestionsData.class));
    }

    /** @return score percentage scenarios from score_data.json */
    @DataProvider(name = "scoreData")
    public static Object[][] scoreData() {
        log.debug("Loading DataProvider scoreData");
        return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("score_data.json", ScoreData.class));
    }

    /** @return viewport sizes from responsive_data.json */
    @DataProvider(name = "responsiveData")
    public static Object[][] responsiveData() {
        log.debug("Loading DataProvider responsiveData");
        return JsonDataReader.toDataProvider(JsonDataReader.readRunnable("responsive_data.json", ResponsiveData.class));
    }
}
