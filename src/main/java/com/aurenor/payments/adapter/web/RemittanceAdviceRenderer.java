package com.aurenor.payments.adapter.web;

import com.aurenor.payments.domain.PaymentInstruction;
import org.apache.commons.text.StringSubstitutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders the remittance advice text sent to creditors, from a template owned by the notifications team.
 * Templates use {{name}} placeholders so they do not collide with Spring's ${...} property syntax.
 */
@Component
public class RemittanceAdviceRenderer {

    static final String DEFAULT_TEMPLATE = "Aurenor Bank remittance advice. Payment {{endToEndId}} of "
            + "{{amount}} {{currency}} to {{creditor}} is {{status}}{{settlementSuffix}}.";

    private final String template;

    public RemittanceAdviceRenderer(@Value("${aurenor.notifications.remittance-template:}") String configured) {
        this.template = configured == null || configured.isBlank() ? DEFAULT_TEMPLATE : configured;
    }

    public String render(PaymentInstruction payment) {
        Map<String, String> values = new HashMap<>();
        values.put("endToEndId", payment.endToEndId());
        values.put("amount", payment.amount().amount().toPlainString());
        values.put("currency", payment.amount().currency().getCurrencyCode());
        values.put("creditor", payment.creditor().name());
        values.put("status", payment.status().name().toLowerCase().replace('_', ' '));
        values.put("settlementSuffix", payment.settlementDate() == null ? "" : ", settling " + payment.settlementDate());
        StringSubstitutor substitutor = new StringSubstitutor(values, "{{", "}}");
        substitutor.setDisableSubstitutionInValues(true);
        return substitutor.replace(template);
    }
}
