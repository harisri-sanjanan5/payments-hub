package com.aurenor.payments.screening;

import com.aurenor.payments.domain.Party;

/**
 * Port: screens a party against sanctions lists. In production this calls the
 * sanctions-screening service; locally and in tests it uses an in-process watchlist.
 */
public interface SanctionsScreening {

    ScreeningResult screen(Party party);
}
