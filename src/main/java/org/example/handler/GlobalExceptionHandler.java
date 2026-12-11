package org.example.handler;

import org.example.domain.DownstreamRejected;
import org.example.domain.DownstreamUnavailable;
import org.example.domain.DuplicateIssue;
import org.example.domain.IssueNotFound;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + " " + err.getDefaultMessage())
                .findFirst()
                .orElse("validation failed");
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("VALIDATION", message, correlationId()));
    }

    @ExceptionHandler(IssueNotFound.class)
    public ResponseEntity<ErrorResponse> handleNotFound(IssueNotFound ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("NOT_FOUND", ex.getMessage(), correlationId()));
    }

    @ExceptionHandler(DuplicateIssue.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateIssue ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("DUPLICATE", ex.getMessage(), correlationId()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArg(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("VALIDATION", ex.getMessage(), correlationId()));
    }

    @ExceptionHandler(UnauthenticatedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthenticated(UnauthenticatedException ex) {
        return ResponseEntity.status(401)
                .body(new ErrorResponse("UNAUTHENTICATED", ex.getMessage(), correlationId()));
    }

    @ExceptionHandler(DownstreamUnavailable.class)
    public ResponseEntity<ErrorResponse> handleUnavailable(DownstreamUnavailable ex) {
        return ResponseEntity.status(503)
                .body(new ErrorResponse("DOWNSTREAM", "downstream unavailable", correlationId()));
    }

    @ExceptionHandler(DownstreamRejected.class)
    public ResponseEntity<ErrorResponse> handleRejected(DownstreamRejected ex) {
        return ResponseEntity.status(422)
                .body(new ErrorResponse("DOWNSTREAM_REJECTED", "downstream rejected the request", correlationId()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL", "unexpected error", correlationId()));
    }

    private String correlationId() {
        String id = MDC.get("correlationId");
        return (id == null || id.isBlank()) ? "missing" : id;
    }
}