package com.aurenor.payments.adapter.web;

import com.aurenor.payments.application.PaymentService;
import com.aurenor.payments.domain.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reviews")
@Tag(name = "Sanctions review", description = "Human review of payments held on a potential sanctions match")
public class ReviewController {

    private final PaymentOperations operations;
    private final PaymentService payments;

    public ReviewController(PaymentOperations operations, PaymentService payments) {
        this.operations = operations;
        this.payments = payments;
    }

    @Operation(summary = "Payments waiting for sanctions review")
    @GetMapping
    public List<PaymentResponse> held() {
        return payments.heldForReview().stream().map(PaymentResponse::from).toList();
    }

    @Operation(summary = "Release or reject a held payment (human reviewers only; maker-checker enforced)")
    @PostMapping("/{id}")
    public PaymentResponse decide(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewDecision decision,
            @RequestHeader(value = ActorResolver.ACTOR_ID_HEADER, required = false) String actorId,
            @RequestHeader(value = ActorResolver.ACTOR_TYPE_HEADER, required = false) String actorType) {
        Actor reviewer = ActorResolver.resolve(actorId, actorType);
        boolean release = "RELEASE".equals(decision.decision());
        return PaymentResponse.from(operations.review(id, release, reviewer, decision.note()));
    }

    public record ReviewDecision(@NotBlank @Pattern(regexp = "RELEASE|REJECT") String decision,
                                 @NotBlank @Size(max = 500) String note) {
    }
}
