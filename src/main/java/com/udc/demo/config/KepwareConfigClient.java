package com.udc.demo.config;

import com.udc.demo.exception.HandleError;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class KepwareConfigClient {

    private final RestClient restClient;
    private final HandleError handleError;

    public KepwareConfigClient(
            RestClient restClient,
            HandleError handleError) {

        this.restClient = restClient;
        this.handleError = handleError;
    }

    public Object get(String path) {
        return restClient.get()
                .uri(path)
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .body(Object.class);
    }

    public Object post(String path, Map<String, Object> body) {
        return restClient.post()
                .uri(path)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .body(Object.class);
    }

    public Object put(String path, Map<String, Object> body) {
        return restClient.put()
                .uri(path)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .body(Object.class);
    }

    public void delete(String path) {
        restClient.delete()
                .uri(path)
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .toBodilessEntity();
    }

    public Object post(String path, String body) {
        return restClient.post()
                .uri(path)
                .body(body)
                .retrieve()
                .body(Object.class);
    }
}