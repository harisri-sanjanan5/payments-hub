package com.aurenor.payments.screening;

import com.aurenor.payments.domain.Party;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * In-process fuzzy name screening against a watchlist.
 *
 * Names are normalised (case, punctuation, whitespace, token order) and compared with a
 * normalised Levenshtein similarity. Anything at or above the threshold is a potential match
 * and must be reviewed by a human in the sanctions team; the hub never auto-clears a hit.
 *
 * The bundled watchlist is entirely fictional and exists for local development and demos.
 */
public class LocalWatchlistScreening implements SanctionsScreening {

    public static final double DEFAULT_THRESHOLD = 0.88;

    private final List<String> watchlist;
    private final List<String> normalisedWatchlist;
    private final double threshold;

    public LocalWatchlistScreening(List<String> watchlist, double threshold) {
        this.watchlist = List.copyOf(watchlist);
        this.normalisedWatchlist = watchlist.stream().map(LocalWatchlistScreening::normalise).toList();
        this.threshold = threshold;
    }

    /** Fictional entries for demos. None of these refer to real people or entities. */
    public static LocalWatchlistScreening withDemoWatchlist() {
        return new LocalWatchlistScreening(List.of(
                "Borislav Kestrin",
                "Marisol Quenteiro Abad",
                "José Ilarramendi Vega",
                "Oryx Meridian Maritime Holdings",
                "Tavros Petrochem Trading FZE",
                "Nikolai Draven Ostrova",
                "Sable Crescent Logistics Ltd",
                "Ilse Varnhagen-Moritz",
                "Ånund Østervåg-Eldør"), DEFAULT_THRESHOLD);
    }

    @Override
    public ScreeningResult screen(Party party) {
        String candidate = normalise(party.name());
        double bestScore = 0.0;
        String bestEntry = null;
        for (int i = 0; i < normalisedWatchlist.size(); i++) {
            double score = similarity(candidate, normalisedWatchlist.get(i));
            if (score > bestScore) {
                bestScore = score;
                bestEntry = watchlist.get(i);
            }
        }
        if (bestScore >= threshold) {
            return new ScreeningResult(ScreeningResult.Outcome.POTENTIAL_MATCH, party.name(), bestEntry, bestScore);
        }
        return ScreeningResult.clear(party.name());
    }

    /** Lower-case, strip punctuation, collapse whitespace and sort tokens so "KESTRIN, Borislav" == "Borislav Kestrin". */
    static String normalise(String name) {
        String cleaned = name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}\\s]", " ").trim();
        return Arrays.stream(cleaned.split("\\s+"))
                .filter(token -> !token.isEmpty())
                .sorted()
                .collect(Collectors.joining(" "));
    }

    static double similarity(String a, String b) {
        int maxLength = Math.max(a.length(), b.length());
        if (maxLength == 0) {
            return 1.0;
        }
        return 1.0 - (double) levenshtein(a, b) / maxLength;
    }

    private static int levenshtein(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
