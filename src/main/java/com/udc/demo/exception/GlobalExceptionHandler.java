package com.udc.demo.exception;

import com.udc.demo.logging.RequestIdFilter;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    GlobalExceptionHandler.class);

    @ExceptionHandler(KepwareApiException.class)
    public ResponseEntity<ProblemDetail> handleKepwareApiException(
            KepwareApiException exception,
            HttpServletRequest request) {

        HttpStatusCode responseStatus =
                mapKepwareStatus(
                        exception.getStatusCode());

        log.atError()
                .addKeyValue(
                        "event",
                        "kepware_request_failed")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .addKeyValue(
                        "kepware.method",
                        exception.getMethod())
                .addKeyValue(
                        "kepware.uri",
                        exception.getUri())
                .addKeyValue(
                        "kepware.status_code",
                        exception.getStatusCode().value())
                .addKeyValue(
                        "kepware.response_body",
                        exception.getResponseBody())
                .log(
                        "Kepware request failed: {} {} -> HTTP {} | body={}",
                        exception.getMethod(),
                        exception.getUri(),
                        exception.getStatusCode().value(),
                        exception.getResponseBody());

        ProblemDetail problem =
                createProblem(
                        responseStatus,
                        "Kepware API request failed",
                        userSafeKepwareMessage(exception),
                        request);

        problem.setProperty(
                "kepwareStatus",
                exception.getStatusCode().value());

        problem.setProperty(
                "kepwareMethod",
                String.valueOf(
                        exception.getMethod()));

        return ResponseEntity
                .status(responseStatus)
                .body(problem);
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ProblemDetail>
    handleKepwareConnectionFailure(
            ResourceAccessException exception,
            HttpServletRequest request) {

        log.atError()
                .addKeyValue(
                        "event",
                        "kepware_connection_failed")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .addKeyValue(
                        "error.type",
                        exception.getClass().getName())
                .setCause(exception)
                .log(
                        "Unable to connect to Kepware");

        ProblemDetail problem =
                createProblem(
                        HttpStatus.BAD_GATEWAY,
                        "Kepware is unavailable",
                        "The application could not connect to Kepware. "
                                + "Verify the Kepware service, host, port, "
                                + "TLS configuration and network connection.",
                        request);

        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail>
    handleIllegalArgument(
            IllegalArgumentException exception,
            HttpServletRequest request) {

        log.atWarn()
                .addKeyValue(
                        "event",
                        "invalid_request")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .addKeyValue(
                        "error.message",
                        exception.getMessage())
                .log(
                        "Request validation failed");

        ProblemDetail problem =
                createProblem(
                        HttpStatus.BAD_REQUEST,
                        "Invalid request",
                        exception.getMessage(),
                        request);

        return ResponseEntity
                .badRequest()
                .body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail>
    handleMalformedJson(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        log.atWarn()
                .addKeyValue(
                        "event",
                        "malformed_json")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .log(
                        "Request body contains invalid JSON");

        ProblemDetail problem =
                createProblem(
                        HttpStatus.BAD_REQUEST,
                        "Malformed JSON",
                        "The request body is not valid JSON "
                                + "or contains an invalid value type.",
                        request);

        return ResponseEntity
                .badRequest()
                .body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail>
    handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        Map<String, String> fieldErrors =
                new LinkedHashMap<>();

        for (FieldError fieldError
                : exception.getBindingResult()
                .getFieldErrors()) {

            fieldErrors.putIfAbsent(
                    fieldError.getField(),
                    fieldError.getDefaultMessage());
        }

        log.atWarn()
                .addKeyValue(
                        "event",
                        "bean_validation_failed")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .addKeyValue(
                        "validation.errors",
                        fieldErrors)
                .log(
                        "Request failed bean validation");

        ProblemDetail problem =
                createProblem(
                        HttpStatus.BAD_REQUEST,
                        "Validation failed",
                        "One or more request fields are invalid.",
                        request);

        problem.setProperty(
                "fieldErrors",
                fieldErrors);

        return ResponseEntity
                .badRequest()
                .body(problem);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail>
    handleDataIntegrityViolation(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {

        log.atError()
                .addKeyValue(
                        "event",
                        "database_constraint_violation")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .setCause(exception)
                .log(
                        "Database constraint violation");

        ProblemDetail problem =
                createProblem(
                        HttpStatus.CONFLICT,
                        "Data conflict",
                        "The requested operation conflicts "
                                + "with existing data.",
                        request);

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(problem);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail>
    handleResponseStatus(
            ResponseStatusException exception,
            HttpServletRequest request) {

        ProblemDetail problem =
                createProblem(
                        exception.getStatusCode(),
                        "Request failed",
                        exception.getReason() == null
                                ? "The request could not be completed."
                                : exception.getReason(),
                        request);

        return ResponseEntity
                .status(exception.getStatusCode())
                .body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail>
    handleUnexpectedException(
            Exception exception,
            HttpServletRequest request) {

        log.atError()
                .addKeyValue(
                        "event",
                        "unexpected_error")
                .addKeyValue(
                        "request.id",
                        currentRequestId())
                .addKeyValue(
                        "error.type",
                        exception.getClass().getName())
                .setCause(exception)
                .log(
                        "Unexpected application error");

        ProblemDetail problem =
                createProblem(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Internal server error",
                        "An unexpected error occurred. "
                                + "Use the requestId when checking server logs.",
                        request);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(problem);
    }

    private ProblemDetail createProblem(
            HttpStatusCode status,
            String title,
            String detail,
            HttpServletRequest request) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        status,
                        detail);

        problem.setTitle(title);

        problem.setInstance(
                URI.create(
                        request.getRequestURI()));

        problem.setProperty(
                "timestamp",
                Instant.now());

        problem.setProperty(
                "requestId",
                currentRequestId());

        return problem;
    }

    private HttpStatusCode mapKepwareStatus(
            HttpStatusCode kepwareStatus) {

        int status =
                kepwareStatus.value();

        /*
         * Các lỗi client từ Kepware thường có thể giữ nguyên.
         */
        if (status >= 400 && status < 500) {
            return kepwareStatus;
        }

        /*
         * Không expose trực tiếp 5xx của dependency.
         * Spring Boot đóng vai trò gateway tới Kepware.
         */
        return HttpStatus.BAD_GATEWAY;
    }

    private String userSafeKepwareMessage(
            KepwareApiException exception) {

        return switch (
                exception.getStatusCode().value()) {

            case 400 ->
                    "Kepware rejected the request payload.";

            case 401 ->
                    "Authentication with Kepware failed.";

            case 403 ->
                    "The Kepware account is not authorized "
                            + "to perform this operation.";

            case 404 ->
                    "The requested Kepware resource was not found.";

            case 409 ->
                    "The Kepware resource already exists "
                            + "or conflicts with the current configuration.";

            case 429 ->
                    "Kepware is receiving too many requests.";

            default ->
                    "Kepware could not complete the request.";
        };
    }

    private String currentRequestId() {

        String requestId =
                MDC.get(
                        RequestIdFilter.REQUEST_ID_MDC_KEY);

        return requestId == null
                ? "unknown"
                : requestId;
    }
}