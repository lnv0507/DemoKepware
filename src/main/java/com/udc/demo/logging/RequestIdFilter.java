package com.udc.demo.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter
        extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER =
            "X-Request-ID";

    public static final String REQUEST_ID_MDC_KEY =
            "requestId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String requestId =
                request.getHeader(
                        REQUEST_ID_HEADER);

        if (requestId == null
                || requestId.isBlank()) {

            requestId =
                    UUID.randomUUID()
                            .toString();
        }

        MDC.put(
                REQUEST_ID_MDC_KEY,
                requestId);

        response.setHeader(
                REQUEST_ID_HEADER,
                requestId);

        long startedAt =
                System.nanoTime();

        try {

            filterChain.doFilter(
                    request,
                    response);

        } finally {

            long durationMs =
                    (System.nanoTime() - startedAt)
                            / 1_000_000;

            LoggerHolder.ACCESS_LOG
                    .atInfo()
                    .addKeyValue(
                            "event",
                            "http_request_completed")
                    .addKeyValue(
                            "request.id",
                            requestId)
                    .addKeyValue(
                            "http.method",
                            request.getMethod())
                    .addKeyValue(
                            "http.path",
                            request.getRequestURI())
                    .addKeyValue(
                            "http.status_code",
                            response.getStatus())
                    .addKeyValue(
                            "duration_ms",
                            durationMs)
                    .log(
                            "HTTP request completed");

            MDC.remove(
                    REQUEST_ID_MDC_KEY);
        }
    }

    private static final class LoggerHolder {

        private static final org.slf4j.Logger ACCESS_LOG =
                org.slf4j.LoggerFactory.getLogger(
                        "HTTP_ACCESS");

        private LoggerHolder() {
        }
    }
}