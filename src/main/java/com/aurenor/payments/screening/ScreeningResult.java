package com.aurenor.payments.screening;

/**
 * Outcome of screening one party name against the sanctions watchlist.
 *
 * @param matchedEntry the watchlist entry that triggered a potential match, or null when clear
 * @param score        similarity in [0, 1]
 */
public record ScreeningResult(Outcome outcome, String screenedName, String matchedEntry, double score) {

    public enum Outcome { CLEAR, POTENTIAL_MATCH }

    public static ScreeningResult clear(String name) {
        return new ScreeningResult(Outcome.CLEAR, name, null, 0.0);
    }

    public boolean isPotentialMatch() {
        return outcome == Outcome.POTENTIAL_MATCH;
    }
}
