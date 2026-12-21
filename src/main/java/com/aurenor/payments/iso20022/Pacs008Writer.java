package com.aurenor.payments.iso20022;

import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.Party;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Produces an FI-to-FI customer credit transfer (pacs.008.001.08) for Fedwire or SWIFT.
 * Fedwire messages identify agents by ABA routing number (clearing system USABA);
 * SWIFT messages identify them by BIC.
 */
public class Pacs008Writer {

    public static final String NAMESPACE = "urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08";
    private static final DateTimeFormatter CREATION_TIME = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final BankIdentity bank;

    public Pacs008Writer(BankIdentity bank) {
        this.bank = bank;
    }

    public String write(PaymentInstruction payment, String messageId, Instant createdAt) {
        if (payment.rail() != PaymentRail.FEDWIRE && payment.rail() != PaymentRail.SWIFT) {
            throw new Iso20022Exception("pacs.008 is only produced for FEDWIRE and SWIFT payments, not " + payment.rail());
        }
        if (payment.settlementDate() == null) {
            throw new Iso20022Exception("Payment " + payment.id() + " has no settlement date; route it first");
        }
        boolean fedwire = payment.rail() == PaymentRail.FEDWIRE;
        StringWriter out = new StringWriter();
        try {
            XMLStreamWriter w = XMLOutputFactory.newInstance().createXMLStreamWriter(out);
            w.writeStartDocument("UTF-8", "1.0");
            w.writeStartElement("Document");
            w.writeDefaultNamespace(NAMESPACE);
            w.writeStartElement("FIToFICstmrCdtTrf");

            w.writeStartElement("GrpHdr");
            element(w, "MsgId", messageId);
            element(w, "CreDtTm", CREATION_TIME.format(createdAt.truncatedTo(ChronoUnit.SECONDS).atOffset(ZoneOffset.UTC)));
            element(w, "NbOfTxs", "1");
            w.writeStartElement("SttlmInf");
            element(w, "SttlmMtd", fedwire ? "CLRG" : "INDA");
            if (fedwire) {
                w.writeStartElement("ClrSys");
                element(w, "Cd", "FDW");
                w.writeEndElement();
            }
            w.writeEndElement(); // SttlmInf
            w.writeEndElement(); // GrpHdr

            w.writeStartElement("CdtTrfTxInf");
            w.writeStartElement("PmtId");
            element(w, "InstrId", payment.id().toString().replace("-", "").substring(0, 32));
            element(w, "EndToEndId", payment.endToEndId());
            element(w, "UETR", payment.uetr().toString());
            w.writeEndElement();

            if (fedwire) {
                w.writeStartElement("PmtTpInf");
                w.writeStartElement("LclInstrm");
                element(w, "Prtry", "CTRC");
                w.writeEndElement();
                w.writeEndElement();
            }

            w.writeStartElement("IntrBkSttlmAmt");
            w.writeAttribute("Ccy", payment.amount().currency().getCurrencyCode());
            w.writeCharacters(payment.amount().amount().setScale(
                    payment.amount().currency().getDefaultFractionDigits()).toPlainString());
            w.writeEndElement();
            element(w, "IntrBkSttlmDt", payment.settlementDate().toString());
            element(w, "ChrgBr", fedwire ? "SLEV" : "SHAR");

            agent(w, "InstgAgt", fedwire, bank.routingNumber(), bank.bic());
            agent(w, "InstdAgt", fedwire, payment.creditorAccount().routingNumber(), payment.creditorAccount().bic());

            party(w, "Dbtr", payment.debtor());
            account(w, "DbtrAcct", payment.debtorAccount());
            agent(w, "DbtrAgt", fedwire, bank.routingNumber(), bank.bic());
            agent(w, "CdtrAgt", fedwire, payment.creditorAccount().routingNumber(), payment.creditorAccount().bic());
            party(w, "Cdtr", payment.creditor());
            account(w, "CdtrAcct", payment.creditorAccount());

            if (payment.purposeCode() != null) {
                w.writeStartElement("Purp");
                element(w, "Cd", payment.purposeCode());
                w.writeEndElement();
            }
            if (payment.remittanceInformation() != null) {
                w.writeStartElement("RmtInf");
                element(w, "Ustrd", payment.remittanceInformation());
                w.writeEndElement();
            }

            w.writeEndElement(); // CdtTrfTxInf
            w.writeEndElement(); // FIToFICstmrCdtTrf
            w.writeEndElement(); // Document
            w.writeEndDocument();
            w.close();
        } catch (XMLStreamException e) {
            throw new Iso20022Exception("Failed to write pacs.008", e);
        }
        return out.toString();
    }

    private static void agent(XMLStreamWriter w, String name, boolean fedwire, String routing, String bic)
            throws XMLStreamException {
        w.writeStartElement(name);
        w.writeStartElement("FinInstnId");
        if (fedwire && routing != null) {
            w.writeStartElement("ClrSysMmbId");
            w.writeStartElement("ClrSysId");
            element(w, "Cd", "USABA");
            w.writeEndElement();
            element(w, "MmbId", routing);
            w.writeEndElement();
        } else if (bic != null) {
            element(w, "BICFI", bic);
        } else {
            throw new Iso20022Exception(name + " has no identifier usable on this rail");
        }
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void party(XMLStreamWriter w, String name, Party party) throws XMLStreamException {
        w.writeStartElement(name);
        element(w, "Nm", party.name());
        w.writeStartElement("PstlAdr");
        element(w, "Ctry", party.country());
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void account(XMLStreamWriter w, String name, AccountRef account) throws XMLStreamException {
        w.writeStartElement(name);
        w.writeStartElement("Id");
        if (account.hasIban()) {
            element(w, "IBAN", account.iban());
        } else {
            w.writeStartElement("Othr");
            element(w, "Id", account.accountNumber());
            w.writeEndElement();
        }
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void element(XMLStreamWriter w, String name, String value) throws XMLStreamException {
        w.writeStartElement(name);
        w.writeCharacters(value);
        w.writeEndElement();
    }
}
