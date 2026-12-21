package com.aurenor.payments.iso20022;

import com.aurenor.payments.domain.PaymentInstruction;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** Produces an FI-to-FI payment status report (pacs.002.001.10) for a single payment. */
public class Pacs002Writer {

    public static final String NAMESPACE = "urn:iso:std:iso:20022:tech:xsd:pacs.002.001.10";

    public String write(PaymentInstruction payment, String messageId, Instant createdAt) {
        StringWriter out = new StringWriter();
        try {
            XMLStreamWriter w = XMLOutputFactory.newInstance().createXMLStreamWriter(out);
            w.writeStartDocument("UTF-8", "1.0");
            w.writeStartElement("Document");
            w.writeDefaultNamespace(NAMESPACE);
            w.writeStartElement("FIToFIPmtStsRpt");

            w.writeStartElement("GrpHdr");
            element(w, "MsgId", messageId);
            element(w, "CreDtTm", DateTimeFormatter.ISO_OFFSET_DATE_TIME
                    .format(createdAt.truncatedTo(ChronoUnit.SECONDS).atOffset(ZoneOffset.UTC)));
            w.writeEndElement();

            w.writeStartElement("TxInfAndSts");
            element(w, "OrgnlEndToEndId", payment.endToEndId());
            element(w, "OrgnlUETR", payment.uetr().toString());
            element(w, "TxSts", payment.status().isoTransactionStatus());
            String reason = payment.rejectionReason();
            if (reason != null) {
                w.writeStartElement("StsRsnInf");
                w.writeStartElement("Rsn");
                element(w, "Cd", reason);
                w.writeEndElement();
                w.writeEndElement();
            }
            w.writeEndElement(); // TxInfAndSts

            w.writeEndElement(); // FIToFIPmtStsRpt
            w.writeEndElement(); // Document
            w.writeEndDocument();
            w.close();
        } catch (XMLStreamException e) {
            throw new Iso20022Exception("Failed to write pacs.002", e);
        }
        return out.toString();
    }

    private static void element(XMLStreamWriter w, String name, String value) throws XMLStreamException {
        w.writeStartElement(name);
        w.writeCharacters(value);
        w.writeEndElement();
    }
}
