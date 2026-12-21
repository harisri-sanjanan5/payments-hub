package com.aurenor.payments.adapter.screening;

import com.aurenor.payments.domain.Party;
import com.aurenor.payments.screening.SanctionsScreening;
import com.aurenor.payments.screening.ScreeningResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * Calls the sanctions-screening service over HTTP.
 *
 * Fails closed: if the service is unavailable, the party is treated as a potential match
 * so the payment is held for human review rather than released unscreened.
 *
 * TODO: migrate from RestTemplate to RestClient (RestTemplate is in maintenance mode).
 */
public class SanctionsServiceClient implements SanctionsScreening {

    private static final Logger log = LoggerFactory.getLogger(SanctionsServiceClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public SanctionsServiceClient(RestTemplateBuilder builder, String baseUrl) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(3))
                .build();
        this.baseUrl = baseUrl;
    }

    @Override
    public ScreeningResult screen(Party party) {
        try {
            ScreenResponse response = restTemplate.postForObject(baseUrl + "/api/v1/screen",
                    new ScreenRequest(party.name(), party.country()), ScreenResponse.class);
            if (response == null) {
                return failClosed(party, "empty response");
            }
            return response.potentialMatch()
                    ? new ScreeningResult(ScreeningResult.Outcome.POTENTIAL_MATCH, party.name(), response.matchedEntry(), response.score())
                    : ScreeningResult.clear(party.name());
        } catch (RestClientException e) {
            return failClosed(party, e.getMessage());
        }
    }

    private ScreeningResult failClosed(Party party, String reason) {
        log.warn("Sanctions service unavailable ({}); holding payment for manual screening", reason);
        return new ScreeningResult(ScreeningResult.Outcome.POTENTIAL_MATCH, party.name(), "SCREENING_UNAVAILABLE", 1.0);
    }

    record ScreenRequest(String name, String country) {
    }

    record ScreenResponse(boolean potentialMatch, String matchedEntry, double score) {
    }
}
