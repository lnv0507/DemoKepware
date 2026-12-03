package com.udc.demo.config;

import lombok.RequiredArgsConstructor;
import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactory;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.client5.http.ssl.TrustAllStrategy;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import javax.net.ssl.SSLContext;

@Configuration
@RequiredArgsConstructor
public class RestClientConfig {

        @Value("${kepware.base-url}")
        private String baseUrl;

        @Value("${kepware.username}")
        private String username;

        @Value("${kepware.password}")
        private String password;

        @Value("${kepware.ssl.trust-all:false}")
        private boolean trustAll;


        @Bean
        public RestClient restClient() throws Exception {

                HttpClient httpClient;
                KepwareRetryProperties retryProperties = new KepwareRetryProperties();

                if (trustAll) {

                        SSLContext sslContext = SSLContextBuilder.create()
                                        .loadTrustMaterial(
                                                        null,
                                                        TrustAllStrategy.INSTANCE)
                                        .build();

                        SSLConnectionSocketFactory sslSocketFactory = SSLConnectionSocketFactoryBuilder.create()
                                        .setSslContext(sslContext)
                                        .setHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                                        .build();

                        PoolingHttpClientConnectionManager connectionManager = PoolingHttpClientConnectionManagerBuilder
                                        .create()
                                        .setSSLSocketFactory(sslSocketFactory)
                                        .build();

                        httpClient = HttpClients.custom()
                                        .setConnectionManager(connectionManager)
                                        .build();

                        HttpClientBuilder httpClientBuilder =
                                HttpClients.custom()
                                        .setConnectionManager(
                                                connectionManager)
                                        .evictExpiredConnections();

                        if (retryProperties.isEnabled()) {

                                httpClientBuilder.setRetryStrategy(
                                        new KepwareHttpRetryStrategy(
                                                retryProperties.getMaxAttempts(),
                                                retryProperties.getDelayMs()));

                        } else {

                                httpClientBuilder.disableAutomaticRetries();
                        }

                } else {

                        httpClient = HttpClients.createDefault();
                }

                HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory(
                                httpClient);

                return RestClient.builder()
                                .baseUrl(baseUrl)
                                .requestFactory(requestFactory)
                                .defaultHeaders(headers -> {
                                        headers.setBasicAuth(username, password);

                                        headers.set(HttpHeaders.ACCEPT, "application/json");

                                        headers.set(HttpHeaders.CONTENT_TYPE, "application/json");

                                        headers.set(HttpHeaders.CONNECTION, "close");
                                })
                                .build();
        }
}