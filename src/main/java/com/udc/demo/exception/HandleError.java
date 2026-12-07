package com.udc.demo.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class HandleError {

    private static final Logger log =
            LoggerFactory.getLogger(HandleError.class);

    private static final int MAX_RESPONSE_BODY_LENGTH = 4_000;

    public void handleError(
            HttpRequest request,
            ClientHttpResponse response)
            throws IOException {

        String responseBody =
                readResponseBody(response);

        String safeResponseBody =
                truncate(responseBody);

        int status =
                response.getStatusCode().value();

        var logEvent = status == 404 ? log.atWarn() : log.atError();
        logEvent
                .addKeyValue(
                        "event",
                        "kepware_api_error")
                .addKeyValue(
                        "http.method",
                        request.getMethod().name())
                .addKeyValue(
                        "http.uri",
                        request.getURI())
                .addKeyValue(
                        "http.status_code",
                        status)
                .addKeyValue(
                        "kepware.response_body",
                        safeResponseBody)
                .log(
                        "Kepware API error: {} {} -> HTTP {} | body={}",
                        request.getMethod().name(),
                        request.getURI(),
                        status,
                        safeResponseBody);

        String message =
                "Kepware request failed: "
                        + request.getMethod()
                        + " "
                        + request.getURI()
                        + " returned HTTP "
                        + status;

        throw new KepwareApiException(
                response.getStatusCode(),
                request.getMethod(),
                request.getURI(),
                message,
                safeResponseBody);
    }

    private String readResponseBody(
            ClientHttpResponse response)
            throws IOException {

        if (response.getBody() == null) {
            return "";
        }

        return new String(
                response.getBody().readAllBytes(),
                StandardCharsets.UTF_8);
    }

    private String truncate(String value) {

        if (value == null || value.isBlank()) {
            return "";
        }

        if (value.length() <= MAX_RESPONSE_BODY_LENGTH) {
            return value;
        }

        return value.substring(
                0,
                MAX_RESPONSE_BODY_LENGTH)
                + "...[truncated]";
    }
}