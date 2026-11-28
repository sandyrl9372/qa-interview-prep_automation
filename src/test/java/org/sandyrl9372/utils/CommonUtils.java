package org.sandyrl9372.utils;

import net.datafaker.Faker;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.RandomUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.exceptions.FrameworkException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Date helpers and random test data (Datafaker / Java Faker API + Apache Commons Lang).
 */
public final class CommonUtils {

    private static final Logger log = LogManager.getLogger(CommonUtils.class);
    private static final ThreadLocal<Faker> FAKER = ThreadLocal.withInitial(Faker::new);

    private CommonUtils() {
    }

    // ---------- Dates ----------

    /**
     * Returns the current date/time in a format.
     *
     * @param pattern date pattern, e.g. {@code dd-MM-yyyy}
     * @return formatted current date
     * @throws FrameworkException if the pattern is invalid
     */
    public static String getCurrentDate(String pattern) {
        return format(LocalDateTime.now(), pattern);
    }

    /**
     * Returns today plus/minus a number of days in a format.
     * <p>Example: {@code getDateFromToday(-1, "dd/MM/yyyy")} gives yesterday.</p>
     *
     * @param days    days to add (negative for the past)
     * @param pattern date pattern
     * @return formatted date
     * @throws FrameworkException if the pattern is invalid
     */
    public static String getDateFromToday(int days, String pattern) {
        return format(LocalDateTime.now().plusDays(days), pattern);
    }

    /**
     * Returns a specific date in a format.
     *
     * @param year    year
     * @param month   month 1-12
     * @param day     day of month
     * @param pattern date pattern
     * @return formatted date
     * @throws FrameworkException if the date or pattern is invalid
     */
    public static String getDate(int year, int month, int day, String pattern) {
        try {
            return LocalDate.of(year, month, day).format(DateTimeFormatter.ofPattern(pattern));
        } catch (Exception e) {
            throw new FrameworkException("Invalid date " + year + "-" + month + "-" + day + " or pattern " + pattern, e);
        }
    }

    /**
     * Converts a date string from one format to another.
     * <p>Example: {@code convertDate("28-11-2026", "dd-MM-yyyy", "yyyy/MM/dd")} gives {@code 2026/11/28}.</p>
     *
     * @param date        date text
     * @param fromPattern current pattern
     * @param toPattern   target pattern
     * @return converted date
     * @throws FrameworkException if the date does not match the pattern
     */
    public static String convertDate(String date, String fromPattern, String toPattern) {
        try {
            LocalDate parsed = LocalDate.parse(date, DateTimeFormatter.ofPattern(fromPattern));
            return parsed.format(DateTimeFormatter.ofPattern(toPattern));
        } catch (DateTimeParseException | IllegalArgumentException e) {
            log.error("Cannot convert date '{}' from '{}' to '{}'", date, fromPattern, toPattern, e);
            throw new FrameworkException("Cannot convert date '" + date + "' from '" + fromPattern + "' to '" + toPattern + "'", e);
        }
    }

    /**
     * Parses a date string.
     *
     * @param date    date text
     * @param pattern date pattern
     * @return parsed date
     * @throws FrameworkException if the date does not match the pattern
     */
    public static LocalDate parseDate(String date, String pattern) {
        try {
            return LocalDate.parse(date, DateTimeFormatter.ofPattern(pattern));
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new FrameworkException("Cannot parse date '" + date + "' with pattern '" + pattern + "'", e);
        }
    }

    // formats a date time with a pattern
    private static String format(LocalDateTime dateTime, String pattern) {
        try {
            return dateTime.format(DateTimeFormatter.ofPattern(pattern));
        } catch (IllegalArgumentException e) {
            throw new FrameworkException("Invalid date pattern: " + pattern, e);
        }
    }

    // ---------- Random data (Faker) ----------

    /** @return random first name */
    public static String randomFirstName() {
        return FAKER.get().name().firstName();
    }

    /** @return random last name */
    public static String randomLastName() {
        return FAKER.get().name().lastName();
    }

    /** @return random full name */
    public static String randomFullName() {
        return FAKER.get().name().fullName();
    }

    /** @return random unique-looking email address */
    public static String randomEmail() {
        return (randomFirstName() + "." + randomAlphanumeric(5) + "@testmail.com").toLowerCase();
    }

    /** @return random 10-digit phone number */
    public static String randomPhoneNumber() {
        return RandomStringUtils.insecure().next(1, "6789") + randomNumeric(9);
    }

    /** @return random street address */
    public static String randomAddress() {
        return FAKER.get().address().fullAddress();
    }

    /** @return random city */
    public static String randomCity() {
        return FAKER.get().address().city();
    }

    /** @return random company name */
    public static String randomCompany() {
        return FAKER.get().company().name();
    }

    /**
     * @param words number of words
     * @return random sentence
     */
    public static String randomSentence(int words) {
        return FAKER.get().lorem().sentence(words);
    }

    /** @return shared-per-thread Faker for anything not covered here */
    public static Faker faker() {
        return FAKER.get();
    }

    // ---------- Random data (Commons Lang) ----------

    /**
     * @param length number of characters
     * @return random letters
     */
    public static String randomAlphabetic(int length) {
        return RandomStringUtils.insecure().nextAlphabetic(length);
    }

    /**
     * @param length number of characters
     * @return random letters and digits
     */
    public static String randomAlphanumeric(int length) {
        return RandomStringUtils.insecure().nextAlphanumeric(length);
    }

    /**
     * @param length number of digits
     * @return random digits as text
     */
    public static String randomNumeric(int length) {
        return RandomStringUtils.insecure().nextNumeric(length);
    }

    /**
     * @param min inclusive minimum
     * @param max exclusive maximum
     * @return random int in range
     */
    public static int randomInt(int min, int max) {
        return RandomUtils.insecure().randomInt(min, max);
    }

    /**
     * Picks a random item from a list.
     *
     * @param items list to pick from
     * @param <T>   item type
     * @return random item
     * @throws FrameworkException if the list is empty
     */
    public static <T> T randomFrom(List<T> items) {
        if (items == null || items.isEmpty()) {
            throw new FrameworkException("Cannot pick a random item from an empty list");
        }
        return items.get(randomInt(0, items.size()));
    }
}
