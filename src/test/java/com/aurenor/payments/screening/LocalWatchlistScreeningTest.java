package com.aurenor.payments.screening;

import com.aurenor.payments.domain.Party;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalWatchlistScreeningTest {

    private final LocalWatchlistScreening screening = LocalWatchlistScreening.withDemoWatchlist();

    @Test
    void exactNameIsPotentialMatch() {
        ScreeningResult result = screening.screen(new Party("Borislav Kestrin", "US"));
        assertTrue(result.isPotentialMatch());
        assertEquals("Borislav Kestrin", result.matchedEntry());
        assertEquals(1.0, result.score(), 0.0001);
    }

    @Test
    void reorderedNameWithPunctuationIsPotentialMatch() {
        assertTrue(screening.screen(new Party("KESTRIN, Borislav", "US")).isPotentialMatch());
    }

    @Test
    void minorMisspellingIsPotentialMatch() {
        assertTrue(screening.screen(new Party("Oryx Meridian Maritme Holdings", "AE")).isPotentialMatch());
    }

    @Test
    void ordinaryCustomerIsClear() {
        ScreeningResult result = screening.screen(new Party("Lindqvist Irrigation Services", "US"));
        assertFalse(result.isPotentialMatch());
        assertEquals(ScreeningResult.Outcome.CLEAR, result.outcome());
    }

    @Test
    void normalisationSortsTokensAndStripsPunctuation() {
        assertEquals("borislav kestrin", LocalWatchlistScreening.normalise("  KESTRIN,   Borislav. "));
    }
}
