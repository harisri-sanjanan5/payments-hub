package com.aurenor.payments.adapter.web;

import com.aurenor.payments.application.AchSubmissionService;
import com.aurenor.payments.domain.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/ach")
@Tag(name = "ACH", description = "Nacha file generation for FedACH")
public class AchController {

    private final PaymentOperations operations;

    public AchController(PaymentOperations operations) {
        this.operations = operations;
    }

    @Operation(summary = "Build the Nacha file for all routed ACH payments settling on a date")
    @PostMapping(path = "/files", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> createFile(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate settlementDate,
            @RequestParam(defaultValue = "A") String modifier,
            @RequestHeader(value = ActorResolver.ACTOR_ID_HEADER, required = false) String actorId,
            @RequestHeader(value = ActorResolver.ACTOR_TYPE_HEADER, required = false) String actorType) {
        if (modifier.length() != 1 || !Character.isLetterOrDigit(modifier.charAt(0))) {
            throw new IllegalArgumentException("File ID modifier must be a single letter or digit");
        }
        Actor actor = ActorResolver.resolve(actorId, actorType);
        AchSubmissionService.AchFile file = operations.createAchFile(settlementDate, modifier.charAt(0), actor);
        if (file.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        String filename = "AURN-ACH-" + settlementDate + "-" + modifier.toUpperCase() + ".txt";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(file.content());
    }
}
