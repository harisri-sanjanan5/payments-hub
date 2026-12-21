package com.aurenor.payments.adapter.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Boots the full service against in-memory H2 with Flyway migrations and synthetic seed data. */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentsApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private static String paymentJson(String endToEndId, String creditorName, String amount) {
        LocalDate executionDate = LocalDate.now().plusDays(7);
        return """
                {
                  "endToEndId": "%s",
                  "debtor": {"name": "Brightwater Orchard Supply Co", "country": "US"},
                  "debtorAccount": {"accountNumber": "4001002001", "routingNumber": "152073419"},
                  "creditor": {"name": "%s", "country": "US"},
                  "creditorAccount": {"accountNumber": "778812340", "routingNumber": "159300266"},
                  "amount": %s,
                  "currency": "USD",
                  "requestedExecutionDate": "%s",
                  "remittanceInformation": "INV-2026-1184"
                }
                """.formatted(endToEndId, creditorName, amount, executionDate);
    }

    @Test
    void initiatesAndFetchesPayment() throws Exception {
        MvcResult created = mvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .header("X-Actor-Id", "ops.analyst.jmorrow")
                        .content(paymentJson("IT-ACH-0001", "Lindqvist Irrigation Services", "4200.00")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("ROUTED"))
                .andExpect(jsonPath("$.rail").value("ACH"))
                .andExpect(jsonPath("$.creditorAccount").value("*****2340"))
                .andReturn();

        String id = JsonPath.read(created.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");

        mvc.perform(get("/api/v1/payments/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endToEndId").value("IT-ACH-0001"))
                .andExpect(jsonPath("$.history.length()").value(3));

        mvc.perform(get("/api/v1/payments/" + id + "/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("RECEIVED"));

        mvc.perform(get("/api/v1/payments/" + id + "/pacs002"))
                .andExpect(status().isOk())
                .andExpect(content -> assertTrue(content.getResponse().getContentAsString().contains("<TxSts>ACTC</TxSts>")));
    }

    @Test
    void rejectsClosedDebtorAccountWithIsoReason() throws Exception {
        String json = paymentJson("IT-ACH-0002", "Lindqvist Irrigation Services", "10.00")
                .replace("4001002001", "4001002999");
        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("AC04"));
    }

    @Test
    void returns400ForMissingAmount() throws Exception {
        String json = paymentJson("IT-ACH-0003", "Lindqvist Irrigation Services", "null");
        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns404ForUnknownPayment() throws Exception {
        mvc.perform(get("/api/v1/payments/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Payment not found"));
    }

    @Test
    void agentCannotReleaseSanctionsHold() throws Exception {
        MvcResult held = mvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Actor-Id", "ops.analyst.jmorrow")
                        .content(paymentJson("IT-ACH-0004", "Kestrin, Borislav", "900.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("HELD_FOR_REVIEW"))
                .andReturn();
        String id = JsonPath.read(held.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");

        mvc.perform(post("/api/v1/reviews/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Actor-Id", "aava-payments-agent")
                        .header("X-Actor-Type", "AGENT")
                        .content("{\"decision\":\"RELEASE\",\"note\":\"auto\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/reviews/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Actor-Id", "sanctions.reviewer.adeyemi")
                        .content("{\"decision\":\"RELEASE\",\"note\":\"False positive, DOB mismatch\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ROUTED"));
    }

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
