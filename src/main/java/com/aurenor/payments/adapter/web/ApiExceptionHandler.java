package com.aurenor.payments.adapter.web;

import com.aurenor.payments.application.PaymentNotFoundException;
import com.aurenor.payments.application.PolicyViolationException;
import com.aurenor.payments.iso20022.Iso20022Exception;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps domain exceptions to RFC 9457 problem details. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(PaymentNotFoundException.class)
    ProblemDetail notFound(PaymentNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Payment not found", e.getMessage());
    }

    @ExceptionHandler(PolicyViolationException.class)
    ProblemDetail policyViolation(PolicyViolationException e) {
        return problem(HttpStatus.FORBIDDEN, "Refused by control", e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflict(IllegalStateException e) {
        return problem(HttpStatus.CONFLICT, "Invalid state", e.getMessage());
    }

    @ExceptionHandler(Iso20022Exception.class)
    ProblemDetail badMessage(Iso20022Exception e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid ISO 20022 message", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
