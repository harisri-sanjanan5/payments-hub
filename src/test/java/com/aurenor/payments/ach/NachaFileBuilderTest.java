package com.aurenor.payments.ach;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NachaFileBuilderTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 21, 14, 5);
    private static final LocalDate EFFECTIVE = LocalDate.of(2026, 12, 22);

    private final NachaFileBuilder builder = new NachaFileBuilder(
            "150000015", "SYNTHETIC ACH OPERATOR", "152073419", "AURENOR BANK NA");

    private static AchBatch payrollBatch() {
        return new AchBatch("Brightwater Orchard", "1004002001", "PPD", "PAYROLL", EFFECTIVE, List.of(
                new AchEntry(AchEntry.CHECKING_CREDIT, "159300266", "778812340", 245_075, "EMP-00017", "Rosa Delacroix-Hart"),
                new AchEntry(AchEntry.SAVINGS_CREDIT, "164488128", "55120098", 18_000, "EMP-00018", "Tomasz Reinholt")));
    }

    @Test
    void everyRecordIs94CharactersAndFileIsBlockedInTens() {
        String file = builder.build(List.of(payrollBatch()), CREATED, 'A');
        String[] lines = file.split("\n");

        assertEquals(10, lines.length);
        for (String line : lines) {
            assertEquals(94, line.length(), "Bad record: [" + line + "]");
        }
        assertEquals("9".repeat(94), lines[9]);
    }

    @Test
    void fileHeaderCarriesRoutingAndCreationStamp() {
        String header = builder.build(List.of(payrollBatch()), CREATED, 'b').split("\n")[0];
        assertTrue(header.startsWith("101 150000015 1520734192612211405B094101"), header);
        assertTrue(header.contains("SYNTHETIC ACH OPERATOR "));
    }

    @Test
    void batchHeaderAndEntriesAreWellFormed() {
        String[] lines = builder.build(List.of(payrollBatch()), CREATED, 'A').split("\n");
        String batchHeader = lines[1];
        assertTrue(batchHeader.startsWith("5220BRIGHTWATER ORCH "), batchHeader);
        assertTrue(batchHeader.contains("PPDPAYROLL"));
        assertTrue(batchHeader.endsWith("152073410000001"));

        String entry = lines[2];
        assertEquals("622", entry.substring(0, 3));
        assertEquals("15930026", entry.substring(3, 11));
        assertEquals("6", entry.substring(11, 12));
        assertEquals("778812340        ", entry.substring(12, 29));
        assertEquals("0000245075", entry.substring(29, 39));
        assertEquals("152073410000001", entry.substring(79, 94));
        assertTrue(lines[3].startsWith("632164488128"));
    }

    @Test
    void controlRecordsCarryEntryHashAndTotals() {
        String[] lines = builder.build(List.of(payrollBatch()), CREATED, 'A').split("\n");
        long expectedHash = 15930026L + 16448812L;

        String batchControl = lines[4];
        assertEquals("8220000002", batchControl.substring(0, 10));
        assertEquals(String.format("%010d", expectedHash), batchControl.substring(10, 20));
        assertEquals("000000000000", batchControl.substring(20, 32));
        assertEquals("000000263075", batchControl.substring(32, 44));

        String fileControl = lines[5];
        assertEquals("9000001000001", fileControl.substring(0, 13));
        assertEquals("00000002", fileControl.substring(13, 21));
        assertEquals(String.format("%010d", expectedHash), fileControl.substring(21, 31));
        assertEquals("000000263075", fileControl.substring(43, 55));
    }

    @Test
    void multipleBatchesAreNumberedSequentially() {
        String[] lines = builder.build(List.of(payrollBatch(), payrollBatch()), CREATED, 'A').split("\n");
        assertTrue(lines[1].endsWith("0000001"));
        assertTrue(lines[5].endsWith("0000002"));
        assertTrue(lines[9].startsWith("9000002"));
        assertEquals(10, lines.length);
    }

    @Test
    void longNamesAreTruncatedAndUpperCased() {
        assertEquals("ROSA DELACROIX-HART MA", NachaFileBuilder.alpha("Rosa Delacroix-Hart Maximilian", 22));
        assertEquals("AB   ", NachaFileBuilder.alpha("ab", 5));
        assertEquals("00042", NachaFileBuilder.numeric(42, 5));
    }

    @Test
    void refusesEmptyFile() {
        assertThrows(IllegalArgumentException.class, () -> builder.build(List.of(), CREATED, 'A'));
    }
}
