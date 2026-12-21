package com.aurenor.payments.ach;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds a Nacha-formatted ACH file: 94-character fixed-width records, blocked in tens.
 *
 * Record types: 1 file header, 5 batch header, 6 entry detail, 8 batch control, 9 file control.
 * Credits only (service class 220); debits are originated by the collections platform.
 */
public class NachaFileBuilder {

    static final int RECORD_LENGTH = 94;
    static final int BLOCKING_FACTOR = 10;
    private static final DateTimeFormatter YYMMDD = DateTimeFormatter.ofPattern("yyMMdd");
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HHmm");

    private final String immediateDestination;
    private final String immediateDestinationName;
    private final String immediateOrigin;
    private final String immediateOriginName;
    private final String odfiRouting;

    /**
     * @param immediateDestination      routing number of the ACH operator (nine digits)
     * @param immediateOrigin           Aurenor's routing number (nine digits)
     */
    public NachaFileBuilder(String immediateDestination, String immediateDestinationName,
                            String immediateOrigin, String immediateOriginName) {
        this.immediateDestination = immediateDestination;
        this.immediateDestinationName = immediateDestinationName;
        this.immediateOrigin = immediateOrigin;
        this.immediateOriginName = immediateOriginName;
        this.odfiRouting = immediateOrigin.substring(0, 8);
    }

    public String build(List<AchBatch> batches, LocalDateTime createdAt, char fileIdModifier) {
        if (batches.isEmpty()) {
            throw new IllegalArgumentException("An ACH file needs at least one batch");
        }
        List<String> records = new ArrayList<>();
        records.add(fileHeader(createdAt, fileIdModifier));

        long fileEntryCount = 0;
        long fileEntryHash = 0;
        long fileCreditTotal = 0;
        int batchNumber = 0;

        for (AchBatch batch : batches) {
            batchNumber++;
            records.add(batchHeader(batch, batchNumber));
            long batchHash = 0;
            long batchCredit = 0;
            int sequence = 0;
            for (AchEntry entry : batch.entries()) {
                sequence++;
                records.add(entryDetail(entry, sequence));
                batchHash += Long.parseLong(entry.receivingRouting().substring(0, 8));
                batchCredit += entry.amountCents();
            }
            records.add(batchControl(batch, batchNumber, batch.entries().size(), batchHash, batchCredit));
            fileEntryCount += batch.entries().size();
            fileEntryHash += batchHash;
            fileCreditTotal += batchCredit;
        }

        int recordCountWithControl = records.size() + 1;
        int blockCount = (recordCountWithControl + BLOCKING_FACTOR - 1) / BLOCKING_FACTOR;
        records.add(fileControl(batches.size(), blockCount, fileEntryCount, fileEntryHash, fileCreditTotal));

        while (records.size() % BLOCKING_FACTOR != 0) {
            records.add("9".repeat(RECORD_LENGTH));
        }

        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).length() != RECORD_LENGTH) {
                throw new IllegalStateException("Record " + (i + 1) + " is " + records.get(i).length()
                        + " characters; Nacha requires " + RECORD_LENGTH);
            }
        }
        return String.join("\n", records) + "\n";
    }

    private String fileHeader(LocalDateTime createdAt, char fileIdModifier) {
        return "1"
                + "01"
                + " " + immediateDestination
                + " " + immediateOrigin
                + YYMMDD.format(createdAt)
                + HHMM.format(createdAt)
                + Character.toUpperCase(fileIdModifier)
                + "094"
                + "10"
                + "1"
                + alpha(immediateDestinationName, 23)
                + alpha(immediateOriginName, 23)
                + alpha("", 8);
    }

    private String batchHeader(AchBatch batch, int batchNumber) {
        return "5"
                + "220"
                + alpha(batch.companyName(), 16)
                + alpha("", 20)
                + alpha(batch.companyId(), 10)
                + alpha(batch.secCode(), 3)
                + alpha(batch.entryDescription(), 10)
                + alpha("", 6)
                + YYMMDD.format(batch.effectiveDate())
                + alpha("", 3)
                + "1"
                + odfiRouting
                + numeric(batchNumber, 7);
    }

    private String entryDetail(AchEntry entry, int sequence) {
        return "6"
                + entry.transactionCode()
                + entry.receivingRouting().substring(0, 8)
                + entry.receivingRouting().charAt(8)
                + alpha(entry.accountNumber(), 17)
                + numeric(entry.amountCents(), 10)
                + alpha(entry.individualId(), 15)
                + alpha(entry.individualName(), 22)
                + alpha("", 2)
                + "0"
                + odfiRouting + numeric(sequence, 7);
    }

    private String batchControl(AchBatch batch, int batchNumber, int entryCount, long entryHash, long creditTotal) {
        return "8"
                + "220"
                + numeric(entryCount, 6)
                + numeric(entryHash, 10)
                + numeric(0, 12)
                + numeric(creditTotal, 12)
                + alpha(batch.companyId(), 10)
                + alpha("", 19)
                + alpha("", 6)
                + odfiRouting
                + numeric(batchNumber, 7);
    }

    private String fileControl(int batchCount, int blockCount, long entryCount, long entryHash, long creditTotal) {
        return "9"
                + numeric(batchCount, 6)
                + numeric(blockCount, 6)
                + numeric(entryCount, 8)
                + numeric(entryHash, 10)
                + numeric(0, 12)
                + numeric(creditTotal, 12)
                + alpha("", 39);
    }

    /** Left-justified, space-padded, upper-case, truncated to width. */
    static String alpha(String value, int width) {
        String v = value == null ? "" : value.toUpperCase(Locale.ROOT);
        if (v.length() > width) {
            return v.substring(0, width);
        }
        return v + " ".repeat(width - v.length());
    }

    /** Right-justified, zero-padded. */
    static String numeric(long value, int width) {
        return String.format("%0" + width + "d", value);
    }
}
