package com.aurenor.payments.iso20022;

import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.Money;
import com.aurenor.payments.domain.Party;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.Priority;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Set;

import static com.aurenor.payments.iso20022.XmlSupport.child;
import static com.aurenor.payments.iso20022.XmlSupport.children;
import static com.aurenor.payments.iso20022.XmlSupport.path;
import static com.aurenor.payments.iso20022.XmlSupport.text;

/**
 * Parses a customer credit transfer initiation (pain.001) into payment instructions.
 * One instruction is produced per CdtTrfTxInf; payment-information-level fields
 * (debtor, debtor agent, execution date, priority) are inherited by each transaction.
 */
public class Pain001Parser {

    static final Set<String> SUPPORTED_NAMESPACES = Set.of(
            "urn:iso:std:iso:20022:tech:xsd:pain.001.001.09",
            "urn:iso:std:iso:20022:tech:xsd:pain.001.001.11");

    public ParsedPain001 parse(InputStream xml, Actor submittedBy) {
        Document document = XmlSupport.parse(xml);
        Element root = document.getDocumentElement();
        if (!"Document".equals(root.getLocalName()) || !SUPPORTED_NAMESPACES.contains(root.getNamespaceURI())) {
            throw new Iso20022Exception("Unsupported message; expected pain.001.001.09 or pain.001.001.11, got "
                    + root.getNamespaceURI());
        }
        Element initiation = child(root, "CstmrCdtTrfInitn");
        if (initiation == null) {
            throw new Iso20022Exception("Missing CstmrCdtTrfInitn");
        }

        String messageId = required(text(initiation, "GrpHdr", "MsgId"), "GrpHdr/MsgId");
        String declaredCount = text(initiation, "GrpHdr", "NbOfTxs");
        String declaredControlSum = text(initiation, "GrpHdr", "CtrlSum");

        List<PaymentInstruction> instructions = new ArrayList<>();
        BigDecimal controlSum = BigDecimal.ZERO;

        for (Element pmtInf : children(initiation, "PmtInf")) {
            Party debtor = new Party(
                    required(text(pmtInf, "Dbtr", "Nm"), "Dbtr/Nm"),
                    text(pmtInf, "Dbtr", "PstlAdr", "Ctry"));
            AccountRef debtorAccount = account(child(pmtInf, "DbtrAcct"), child(pmtInf, "DbtrAgt"));
            LocalDate executionDate = date(pmtInf);
            Priority priority = Priority.fromIso(text(pmtInf, "PmtTpInf", "InstrPrty"));

            for (Element tx : children(pmtInf, "CdtTrfTxInf")) {
                Element instdAmt = path(tx, "Amt", "InstdAmt");
                if (instdAmt == null) {
                    throw new Iso20022Exception("Missing Amt/InstdAmt");
                }
                BigDecimal amount = new BigDecimal(instdAmt.getTextContent().trim());
                controlSum = controlSum.add(amount);

                PaymentInstruction instruction = PaymentInstruction.builder()
                        .messageId(messageId)
                        .endToEndId(required(text(tx, "PmtId", "EndToEndId"), "PmtId/EndToEndId"))
                        .debtor(debtor)
                        .debtorAccount(debtorAccount)
                        .creditor(new Party(required(text(tx, "Cdtr", "Nm"), "Cdtr/Nm"),
                                text(tx, "Cdtr", "PstlAdr", "Ctry")))
                        .creditorAccount(account(child(tx, "CdtrAcct"), child(tx, "CdtrAgt")))
                        .amount(new Money(amount, Currency.getInstance(instdAmt.getAttribute("Ccy"))))
                        .requestedExecutionDate(executionDate)
                        .priority(priority)
                        .remittanceInformation(text(tx, "RmtInf", "Ustrd"))
                        .purposeCode(text(tx, "Purp", "Cd"))
                        .initiatedBy(submittedBy)
                        .build();
                instructions.add(instruction);
            }
        }

        if (instructions.isEmpty()) {
            throw new Iso20022Exception("Message contains no credit transfer transactions");
        }
        if (declaredCount != null && Integer.parseInt(declaredCount) != instructions.size()) {
            throw new Iso20022Exception("GrpHdr/NbOfTxs is " + declaredCount + " but message contains "
                    + instructions.size() + " transactions");
        }
        if (declaredControlSum != null && new BigDecimal(declaredControlSum).compareTo(controlSum) != 0) {
            throw new Iso20022Exception("GrpHdr/CtrlSum " + declaredControlSum + " does not match sum of amounts "
                    + controlSum.toPlainString());
        }
        return new ParsedPain001(messageId, instructions);
    }

    private static AccountRef account(Element acct, Element agent) {
        String iban = text(acct, "Id", "IBAN");
        String other = text(acct, "Id", "Othr", "Id");
        String bic = text(agent, "FinInstnId", "BICFI");
        String routing = text(agent, "FinInstnId", "ClrSysMmbId", "MmbId");
        return new AccountRef(other, iban, routing, bic);
    }

    private static LocalDate date(Element pmtInf) {
        // pain.001.001.09+ wraps the date in a choice: ReqdExctnDt/Dt or ReqdExctnDt/DtTm
        String value = text(pmtInf, "ReqdExctnDt", "Dt");
        if (value == null) {
            String dateTime = text(pmtInf, "ReqdExctnDt", "DtTm");
            value = dateTime == null ? null : dateTime.substring(0, 10);
        }
        try {
            return LocalDate.parse(required(value, "ReqdExctnDt"));
        } catch (DateTimeParseException e) {
            throw new Iso20022Exception("Invalid ReqdExctnDt: " + value, e);
        }
    }

    private static String required(String value, String path) {
        if (value == null || value.isBlank()) {
            throw new Iso20022Exception("Missing mandatory element " + path);
        }
        return value;
    }

    public record ParsedPain001(String messageId, List<PaymentInstruction> instructions) {
    }
}
