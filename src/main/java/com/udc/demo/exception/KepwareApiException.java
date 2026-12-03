package com.udc.demo.exception;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;

import java.net.URI;

public class KepwareApiException extends RuntimeException {

    private final HttpStatusCode statusCode;
    private final HttpMethod method;
    private final URI uri;
    private final String responseBody;

    public KepwareApiException(
            HttpStatusCode statusCode,
            HttpMethod method,
            URI uri,
            String message,
            String responseBody) {

        super(message);

        this.statusCode = statusCode;
        this.method = method;
        this.uri = uri;
        this.responseBody = responseBody;
    }

    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public HttpMethod getMethod() {
        return method;
    }

    public URI getUri() {
        return uri;
    }

    public String getResponseBody() {
        return responseBody;
    }
}