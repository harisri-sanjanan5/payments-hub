package com.aurenor.payments.config;

import com.aurenor.payments.ach.NachaFileBuilder;
import com.aurenor.payments.adapter.screening.SanctionsServiceClient;
import com.aurenor.payments.application.AchSubmissionService;
import com.aurenor.payments.application.MessageExportService;
import com.aurenor.payments.application.PaymentService;
import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.application.port.EventPublisher;
import com.aurenor.payments.application.port.IdempotencyStore;
import com.aurenor.payments.application.port.PaymentRepository;
import com.aurenor.payments.iso20022.BankIdentity;
import com.aurenor.payments.iso20022.Pacs002Writer;
import com.aurenor.payments.iso20022.Pacs008Writer;
import com.aurenor.payments.iso20022.Pain001Parser;
import com.aurenor.payments.routing.BusinessCalendar;
import com.aurenor.payments.routing.RailRouter;
import com.aurenor.payments.routing.RoutingPolicy;
import com.aurenor.payments.screening.LocalWatchlistScreening;
import com.aurenor.payments.screening.SanctionsScreening;
import com.aurenor.payments.validation.AccountDirectory;
import com.aurenor.payments.validation.PaymentLimits;
import com.aurenor.payments.validation.PaymentValidator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Wires the framework-free domain into Spring. Domain classes carry no Spring
 * annotations so they can be unit-tested without a container.
 */
@Configuration
@EnableConfigurationProperties(PaymentsProperties.class)
public class PaymentsConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    BankIdentity bankIdentity(PaymentsProperties props) {
        return new BankIdentity(props.getBankName(), props.getBankBic(), props.getBankRoutingNumber());
    }

    @Bean
    RoutingPolicy routingPolicy(PaymentsProperties props) {
        return new RoutingPolicy(
                props.getBankRoutingNumber(),
                props.getWireThreshold(),
                props.getSameDayAchLimit(),
                LocalTime.parse(props.getSameDayAchCutoff()),
                LocalTime.parse(props.getFedwireCutoff()),
                ZoneId.of(props.getOperatingZone()));
    }

    @Bean
    BusinessCalendar businessCalendar() {
        return new BusinessCalendar();
    }

    @Bean
    RailRouter railRouter(RoutingPolicy policy, BusinessCalendar calendar, Clock clock) {
        return new RailRouter(policy, calendar, clock);
    }

    @Bean
    PaymentValidator paymentValidator(AccountDirectory accounts, PaymentsProperties props, Clock clock) {
        PaymentLimits defaults = PaymentLimits.defaults();
        return new PaymentValidator(accounts,
                new PaymentLimits(props.getMaxSingleAmount(), defaults.supportedCurrencies(), defaults.maxDaysInFuture()),
                clock);
    }

    @Bean
    SanctionsScreening sanctionsScreening(PaymentsProperties props, RestTemplateBuilder restTemplateBuilder) {
        if ("remote".equalsIgnoreCase(props.getScreeningMode())) {
            return new SanctionsServiceClient(restTemplateBuilder, props.getScreeningServiceUrl());
        }
        return LocalWatchlistScreening.withDemoWatchlist();
    }

    @Bean
    PaymentService paymentService(PaymentValidator validator, SanctionsScreening screening, RailRouter router,
                                  PaymentRepository payments, IdempotencyStore idempotency, AuditLog audit,
                                  EventPublisher events, Clock clock) {
        return new PaymentService(validator, screening, router, payments, idempotency, audit, events, clock);
    }

    @Bean
    NachaFileBuilder nachaFileBuilder(PaymentsProperties props) {
        return new NachaFileBuilder(props.getAchOperatorRouting(), props.getAchOperatorName(),
                props.getBankRoutingNumber(), props.getBankName());
    }

    @Bean
    AchSubmissionService achSubmissionService(PaymentRepository payments, NachaFileBuilder builder, AuditLog audit,
                                              EventPublisher events, Clock clock) {
        return new AchSubmissionService(payments, builder, audit, events, clock);
    }

    @Bean
    Pain001Parser pain001Parser() {
        return new Pain001Parser();
    }

    @Bean
    MessageExportService messageExportService(PaymentService payments, BankIdentity bank, Clock clock) {
        return new MessageExportService(payments, new Pacs008Writer(bank), new Pacs002Writer(), clock);
    }
}
