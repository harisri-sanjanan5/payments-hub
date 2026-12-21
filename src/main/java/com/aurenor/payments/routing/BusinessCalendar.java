package com.aurenor.payments.routing;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * Federal Reserve banking days. FedACH and Fedwire do not settle on weekends or
 * Federal Reserve holidays. When a holiday falls on a Saturday, Reserve Banks are
 * open the preceding Friday, so no Friday holiday is listed for those years.
 *
 * TODO(payments-platform): holidays are hard-coded through 2027. Load them from
 * configuration or the reference-data service before the 2028 calendar is needed.
 */
public class BusinessCalendar {

    private static final Set<LocalDate> FED_HOLIDAYS = Set.of(
            // 2026
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 19),
            LocalDate.of(2026, 2, 16),
            LocalDate.of(2026, 5, 25),
            LocalDate.of(2026, 6, 19),
            LocalDate.of(2026, 9, 7),
            LocalDate.of(2026, 10, 12),
            LocalDate.of(2026, 11, 11),
            LocalDate.of(2026, 11, 26),
            LocalDate.of(2026, 12, 25),
            // 2027
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 18),
            LocalDate.of(2027, 2, 15),
            LocalDate.of(2027, 5, 31),
            LocalDate.of(2027, 7, 5),
            LocalDate.of(2027, 9, 6),
            LocalDate.of(2027, 10, 11),
            LocalDate.of(2027, 11, 11),
            LocalDate.of(2027, 11, 25));

    public boolean isBusinessDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY && !FED_HOLIDAYS.contains(date);
    }

    /** The given date if it is a business day, otherwise the next one. */
    public LocalDate onOrAfter(LocalDate date) {
        LocalDate candidate = date;
        while (!isBusinessDay(candidate)) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    /** The first business day strictly after the given date. */
    public LocalDate nextBusinessDay(LocalDate date) {
        return onOrAfter(date.plusDays(1));
    }
}
