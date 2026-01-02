package com.swingtrading.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Utility class for date/time operations and market hours checking.
 */
public class DateUtils {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    /**
     * Gets current date in IST timezone.
     */
    public static LocalDate getCurrentDate() {
        return LocalDate.now(IST_ZONE);
    }

    /**
     * Gets current date-time in IST timezone.
     */
    public static LocalDateTime getCurrentDateTime() {
        return LocalDateTime.now(IST_ZONE);
    }

    /**
     * Formats a LocalDate to string (yyyy-MM-dd).
     */
    public static String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_FORMATTER) : "";
    }

    /**
     * Formats a LocalDateTime to string (yyyy-MM-dd HH:mm:ss).
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATETIME_FORMATTER) : "";
    }

    /**
     * Parses a date string (yyyy-MM-dd) to LocalDate.
     */
    public static LocalDate parseDate(String dateStr) {
        try {
            return LocalDate.parse(dateStr, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            System.err.println("Error parsing date: " + dateStr);
            return null;
        }
    }

    /**
     * Parses a datetime string (yyyy-MM-dd HH:mm:ss) to LocalDateTime.
     */
    public static LocalDateTime parseDateTime(String dateTimeStr) {
        try {
            return LocalDateTime.parse(dateTimeStr, DATETIME_FORMATTER);
        } catch (DateTimeParseException e) {
            System.err.println("Error parsing datetime: " + dateTimeStr);
            return null;
        }
    }

    /**
     * Checks if current time is within market hours (IST).
     */
    public static boolean isMarketOpen() {
        LocalTime now = LocalTime.now(IST_ZONE);
        LocalDate today = getCurrentDate();
        DayOfWeek dayOfWeek = today.getDayOfWeek();

        // Market closed on weekends
        if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            return false;
        }

        ConfigManager config = ConfigManager.getInstance();
        LocalTime marketOpen = LocalTime.parse(config.getMarketOpenTime());
        LocalTime marketClose = LocalTime.parse(config.getMarketCloseTime());

        return now.isAfter(marketOpen) && now.isBefore(marketClose);
    }

    /**
     * Checks if today is a trading day (Monday-Friday).
     */
    public static boolean isTradingDay() {
        DayOfWeek dayOfWeek = getCurrentDate().getDayOfWeek();
        return dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY;
    }

    /**
     * Gets the previous trading day (skips weekends).
     */
    public static LocalDate getPreviousTradingDay(LocalDate date) {
        LocalDate previousDay = date.minusDays(1);
        while (previousDay.getDayOfWeek() == DayOfWeek.SATURDAY ||
               previousDay.getDayOfWeek() == DayOfWeek.SUNDAY) {
            previousDay = previousDay.minusDays(1);
        }
        return previousDay;
    }

    /**
     * Gets the next trading day (skips weekends).
     */
    public static LocalDate getNextTradingDay(LocalDate date) {
        LocalDate nextDay = date.plusDays(1);
        while (nextDay.getDayOfWeek() == DayOfWeek.SATURDAY ||
               nextDay.getDayOfWeek() == DayOfWeek.SUNDAY) {
            nextDay = nextDay.plusDays(1);
        }
        return nextDay;
    }

    /**
     * Calculates number of trading days between two dates (excluding weekends).
     */
    public static long getTradingDaysBetween(LocalDate startDate, LocalDate endDate) {
        long days = 0;
        LocalDate current = startDate;

        while (!current.isAfter(endDate)) {
            if (current.getDayOfWeek() != DayOfWeek.SATURDAY &&
                current.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days++;
            }
            current = current.plusDays(1);
        }

        return days;
    }

    /**
     * Converts Unix timestamp (seconds) to LocalDate.
     */
    public static LocalDate fromUnixTimestamp(long timestamp) {
        return Instant.ofEpochSecond(timestamp)
                .atZone(IST_ZONE)
                .toLocalDate();
    }

    /**
     * Converts LocalDate to Unix timestamp (seconds at start of day IST).
     */
    public static long toUnixTimestamp(LocalDate date) {
        return date.atStartOfDay(IST_ZONE).toEpochSecond();
    }
}
