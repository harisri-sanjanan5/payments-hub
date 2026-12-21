package com.aurenor.payments.iso20022;

import com.aurenor.payments.TestData;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.Priority;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Iso20022MessagesTest {

    private final Pain001Parser parser = new Pain001Parser();
    private final Pacs008Writer pacs008 = new Pacs008Writer(BankIdentity.aurenor());

    @Test
    void parsesMixedPain001IntoInstructions() {
        Pain001Parser.ParsedPain001 parsed = parser.parse(resource("/iso20022/pain001-mixed.xml"), TestData.OPS_ANALYST);
        List<PaymentInstruction> payments = parsed.instructions();

        assertEquals("BWOS-20261221-0001", parsed.messageId());
        assertEquals(3, payments.size());

        PaymentInstruction ach = payments.get(0);
        assertEquals("BWOS-INV-1184", ach.endToEndId());
        assertEquals("4001002001", ach.debtorAccount().accountNumber());
        assertEquals("159300266", ach.creditorAccount().routingNumber());
        assertEquals("4200.00", ach.amount().amount().toPlainString());
        assertEquals("SUPP", ach.purposeCode());
        assertEquals(Priority.NORM, ach.priority());
        assertEquals(LocalDate.of(2026, 12, 21), ach.requestedExecutionDate());

        PaymentInstruction eur = payments.get(2);
        assertEquals("EUR", eur.amount().currency().getCurrencyCode());
        assertEquals("DE89370400440532013000", eur.creditorAccount().iban());
        assertEquals("EXMPDEF0XXX", eur.creditorAccount().bic());
        assertEquals("DE", eur.creditor().country());
        assertEquals(LocalDate.of(2026, 12, 22), eur.requestedExecutionDate());
    }

    @Test
    void rejectsControlSumMismatch() {
        String xml = readResource("/iso20022/pain001-mixed.xml").replace("<CtrlSum>314200.00</CtrlSum>", "<CtrlSum>1.00</CtrlSum>");
        Iso20022Exception e = assertThrows(Iso20022Exception.class,
                () -> parser.parse(stream(xml), TestData.OPS_ANALYST));
        assertTrue(e.getMessage().contains("CtrlSum"));
    }

    @Test
    void rejectsTransactionCountMismatch() {
        String xml = readResource("/iso20022/pain001-mixed.xml").replace("<NbOfTxs>3</NbOfTxs>", "<NbOfTxs>4</NbOfTxs>");
        assertThrows(Iso20022Exception.class, () -> parser.parse(stream(xml), TestData.OPS_ANALYST));
    }

    @Test
    void rejectsUnsupportedMessageType() {
        String xml = "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pain.008.001.08\"/>";
        assertThrows(Iso20022Exception.class, () -> parser.parse(stream(xml), TestData.OPS_ANALYST));
    }

    @Test
    void refusesDoctypeToPreventXxe() {
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]>"
                + "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pain.001.001.09\"><CstmrCdtTrfInitn>"
                + "<GrpHdr><MsgId>&xxe;</MsgId></GrpHdr></CstmrCdtTrfInitn></Document>";
        assertThrows(Iso20022Exception.class, () -> parser.parse(stream(xml), TestData.OPS_ANALYST));
    }

    @Test
    void writesFedwirePacs008WithAbaAgents() {
        PaymentInstruction payment = TestData.domesticPayment("300000.00", LocalDate.of(2026, 12, 21))
                .rail(PaymentRail.FEDWIRE).settlementDate(LocalDate.of(2026, 12, 21)).build();

        String xml = pacs008.write(payment, "AURNP8202612210000000001", Instant.parse("2026-12-21T15:00:00Z"));
        Document doc = XmlSupport.parse(stream(xml));

        assertEquals(Pacs008Writer.NAMESPACE, doc.getDocumentElement().getNamespaceURI());
        assertTrue(xml.contains("<Cd>FDW</Cd>"));
        assertTrue(xml.contains("<MmbId>152073419</MmbId>"));
        assertTrue(xml.contains("<MmbId>159300266</MmbId>"));
        assertTrue(xml.contains("<IntrBkSttlmAmt Ccy=\"USD\">300000.00</IntrBkSttlmAmt>"));
        assertTrue(xml.contains("<UETR>" + payment.uetr() + "</UETR>"));
        assertTrue(xml.contains("<ChrgBr>SLEV</ChrgBr>"));
    }

    @Test
    void writesSwiftPacs008WithBicsAndIban() {
        PaymentInstruction payment = TestData.crossBorderPayment("10000.00", LocalDate.of(2026, 12, 22))
                .rail(PaymentRail.SWIFT).settlementDate(LocalDate.of(2026, 12, 22)).build();

        String xml = pacs008.write(payment, "AURNP8202612210000000002", Instant.parse("2026-12-21T15:00:00Z"));

        assertNotNull(XmlSupport.parse(stream(xml)));
        assertTrue(xml.contains("<BICFI>AURNUS30XXX</BICFI>"));
        assertTrue(xml.contains("<BICFI>EXMPDEF0XXX</BICFI>"));
        assertTrue(xml.contains("<IBAN>DE89370400440532013000</IBAN>"));
        assertTrue(xml.contains("<ChrgBr>SHAR</ChrgBr>"));
    }

    @Test
    void escapesSpecialCharactersInNames() {
        PaymentInstruction payment = TestData.domesticPayment("300000.00", LocalDate.of(2026, 12, 21))
                .creditor(new com.aurenor.payments.domain.Party("Lindqvist & Sons <Irrigation>", "US"))
                .rail(PaymentRail.FEDWIRE).settlementDate(LocalDate.of(2026, 12, 21)).build();
        String xml = pacs008.write(payment, "AURNP8202612210000000003", Instant.parse("2026-12-21T15:00:00Z"));
        assertTrue(xml.contains("Lindqvist &amp; Sons &lt;Irrigation&gt;"));
    }

    @Test
    void refusesPacs008ForAch() {
        PaymentInstruction payment = TestData.domesticPayment("100.00", LocalDate.of(2026, 12, 21))
                .rail(PaymentRail.ACH).settlementDate(LocalDate.of(2026, 12, 21)).build();
        assertThrows(Iso20022Exception.class, () -> pacs008.write(payment, "X", Instant.EPOCH));
    }

    private static InputStream resource(String path) {
        InputStream in = Iso20022MessagesTest.class.getResourceAsStream(path);
        if (in == null) {
            throw new IllegalStateException("Missing test resource " + path);
        }
        return in;
    }

    private static String readResource(String path) {
        try (InputStream in = resource(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static InputStream stream(String xml) {
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
