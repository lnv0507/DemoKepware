package com.udc.demo.config;

import org.apache.hc.client5.http.HttpRequestRetryStrategy;
import org.apache.hc.core5.http.HttpRequest;
import org.apache.hc.core5.http.HttpResponse;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.util.TimeValue;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Set;

public class KepwareHttpRetryStrategy
        implements HttpRequestRetryStrategy {

    private static final Set<Integer> RETRYABLE_STATUS_CODES =
            Set.of(
                    429,
                    502,
                    503,
                    504);

    private static final Set<String> IDEMPOTENT_METHODS =
            Set.of(
                    "GET",
                    "HEAD",
                    "OPTIONS",
                    "PUT",
                    "DELETE");

    private final int maxRetries;
    private final TimeValue retryInterval;

    public KepwareHttpRetryStrategy(
            int maxAttempts,
            long delayMs) {

        this.maxRetries =
                Math.max(0, maxAttempts - 1);

        this.retryInterval =
                TimeValue.ofMilliseconds(
                        Math.max(0, delayMs));
    }

    @Override
    public boolean retryRequest(
            HttpRequest request,
            IOException exception,
            int execCount,
            HttpContext context) {

        if (execCount > maxRetries) {
            return false;
        }

        if (!isIdempotent(request)) {
            return false;
        }

        if (exception instanceof InterruptedIOException) {
            return false;
        }

        if (exception instanceof UnknownHostException) {
            return false;
        }

        /*
         * Retry các lỗi mạng tạm thời.
         */
        return exception instanceof ConnectException
                || exception instanceof SocketException
                || exception.getCause() instanceof ConnectException
                || exception.getCause() instanceof SocketException;
    }

    @Override
    public boolean retryRequest(
            HttpResponse response,
            int execCount,
            HttpContext context) {

        if (execCount > maxRetries) {
            return false;
        }

        int statusCode =
                response.getCode();

        return RETRYABLE_STATUS_CODES.contains(
                statusCode);
    }

    @Override
    public TimeValue getRetryInterval(
            HttpResponse response,
            int execCount,
            HttpContext context) {

        return retryInterval;
    }

    private boolean isIdempotent(
            HttpRequest request) {

        return IDEMPOTENT_METHODS.contains(
                request.getMethod().toUpperCase());
    }
}