package com.aurenor.payments.adapter.web;

import com.aurenor.payments.application.MessageExportService;
import com.aurenor.payments.application.PaymentService;
import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.iso20022.Pain001Parser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "Payment initiation, status and ISO 20022 messages")
public class PaymentController {

    private final PaymentOperations operations;
    private final PaymentService payments;
    private final MessageExportService messages;
    private final Pain001Parser pain001Parser;
    private final RemittanceAdviceRenderer adviceRenderer;

    public PaymentController(PaymentOperations operations, PaymentService payments, MessageExportService messages,
                             Pain001Parser pain001Parser, RemittanceAdviceRenderer adviceRenderer) {
        this.operations = operations;
        this.payments = payments;
        this.messages = messages;
        this.pain001Parser = pain001Parser;
        this.adviceRenderer = adviceRenderer;
    }

    @Operation(summary = "Initiate a single credit transfer")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PaymentResponse> initiate(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = ActorResolver.ACTOR_ID_HEADER, required = false) String actorId,
            @RequestHeader(value = ActorResolver.ACTOR_TYPE_HEADER, required = false) String actorType) {
        Actor actor = ActorResolver.resolve(actorId, actorType);
        PaymentInstruction payment = operations.submit(request.toDomain(actor), idempotencyKey);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(payment.id()).toUri();
        return ResponseEntity.created(location).body(PaymentResponse.from(payment));
    }

    @Operation(summary = "Upload a pain.001 customer credit transfer initiation")
    @PostMapping(path = "/pain001", consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE})
    public List<PaymentResponse> uploadPain001(
            @RequestBody String xml,
            @RequestHeader(value = ActorResolver.ACTOR_ID_HEADER, required = false) String actorId,
            @RequestHeader(value = ActorResolver.ACTOR_TYPE_HEADER, required = false) String actorType) {
        Actor actor = ActorResolver.resolve(actorId, actorType);
        Pain001Parser.ParsedPain001 parsed = pain001Parser.parse(
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), actor);
        return operations.submitAll(parsed.instructions(), parsed.messageId()).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @Operation(summary = "Get a payment and its status history")
    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(payments.get(id));
    }

    @Operation(summary = "Audit trail for a payment")
    @GetMapping("/{id}/audit")
    public List<AuditLog.Entry> audit(@PathVariable UUID id) {
        return payments.auditTrail(id);
    }

    @Operation(summary = "pacs.008 FI-to-FI customer credit transfer (Fedwire and SWIFT payments)")
    @GetMapping(path = "/{id}/pacs008", produces = MediaType.APPLICATION_XML_VALUE)
    public String pacs008(@PathVariable UUID id) {
        return messages.pacs008(id);
    }

    @Operation(summary = "pacs.002 payment status report")
    @GetMapping(path = "/{id}/pacs002", produces = MediaType.APPLICATION_XML_VALUE)
    public String pacs002(@PathVariable UUID id) {
        return messages.pacs002(id);
    }

    @Operation(summary = "Plain-text remittance advice for the creditor")
    @GetMapping(path = "/{id}/advice", produces = MediaType.TEXT_PLAIN_VALUE)
    public String advice(@PathVariable UUID id) {
        return adviceRenderer.render(payments.get(id));
    }
}
