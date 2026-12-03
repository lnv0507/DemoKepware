package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.dto.CreateRestServerRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class RestServerService {

    private static final String REST_SERVERS_PATH =
            "/config/v1/project/_iot_gateway/rest_servers";

    private final KepwareConfigClient kepwareConfigClient;

    private final ObjectMapper objectMapper;

    public Object createRestServer(
            CreateRestServerRequest request) {

        String body =
                objectMapper.writeValueAsString(
                        request);

        return kepwareConfigClient.post(
                REST_SERVERS_PATH,
                body);
    }

    public Object getRestServers() {

        return kepwareConfigClient.get(
                REST_SERVERS_PATH);
    }

    public Object getRestServer(
            String serverName) {

        return kepwareConfigClient.get(
                REST_SERVERS_PATH
                        + "/"
                        + encode(serverName));
    }

    public void deleteRestServer(
            String serverName) {

        kepwareConfigClient.delete(
                REST_SERVERS_PATH
                        + "/"
                        + encode(serverName));
    }

    private String encode(
            String value) {

        return UriUtils.encodePathSegment(
                value,
                StandardCharsets.UTF_8);
    }
}