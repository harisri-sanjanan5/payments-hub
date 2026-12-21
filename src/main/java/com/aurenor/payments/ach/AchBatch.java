package com.aurenor.payments.ach;

import java.time.LocalDate;
import java.util.List;

/**
 * A Nacha batch: one company, one SEC code, one effective date.
 *
 * @param secCode          PPD (consumer) or CCD (corporate)
 * @param entryDescription shown on the receiver's statement (max 10), e.g. PAYROLL
 */
public record AchBatch(String companyName, String companyId, String secCode, String entryDescription,
                       LocalDate effectiveDate, List<AchEntry> entries) {
}
