package com.udc.demo.service;

import com.udc.demo.cache.CacheNames;
import com.udc.demo.dto.CreateChannelRequest;
import com.udc.demo.dto.UpdateChannelRequest;
import com.udc.demo.entity.ChannelEntity;
import com.udc.demo.exception.HandleError;
import com.udc.demo.repository.ChannelRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class ChannelService {

        private static final String CHANNELS_PATH = "/config/v1/project/channels";

        private final RestClient kepwareRestClient;
        private final ObjectMapper objectMapper;
        private final HandleError handleError;
        private final ChannelRepository channelRepository;

        @Transactional
        @Cacheable(
                cacheNames = CacheNames.CHANNEL_LIST,
                key = "'all'",
                sync = true)
        public List<ChannelEntity> getChannels() {
                return channelRepository
                        .findAllByOrderByNameAsc();
        }

        @Transactional
        @Cacheable(
                cacheNames = CacheNames.CHANNELS,
                key = "T(com.udc.demo.cache.CacheKeys)"
                        + ".channel(#channelName)",
                sync = true)
        public ChannelEntity getChannel(
                String channelName) {

                return channelRepository
                        .findByName(
                                channelName)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Channel not found: "
                                                + channelName));
        }

        @Transactional
        public Object createChannel(
                CreateChannelRequest request) throws Exception {

                if (channelRepository.existsByName(
                        request.getName())) {

                        throw new IllegalArgumentException(
                                "Channel already exists: "
                                        + request.getName());
                }

                String json =
                        objectMapper.writeValueAsString(
                                request);

                Object response =
                        kepwareRestClient.post()
                                .uri(CHANNELS_PATH)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .body(json)
                                .retrieve()
                                .onStatus(
                                        HttpStatusCode::isError,
                                        handleError::handleError)
                                .body(Object.class);

                ChannelEntity entity =
                        new ChannelEntity();

                entity.setName(
                        request.getName());

                entity.setDescription(
                        request.getDescription());

                entity.setDriver(
                        request.getDriver());

                entity.setKepwareProjectId(
                        extractProjectId(
                                response));

                entity.setSyncStatus(
                        "SYNCED");

                entity.setSyncError(
                        null);

                channelRepository.save(
                        entity);

                return response;
        }
        @Transactional
        public ChannelEntity updateChannel(
                String channelName,
                UpdateChannelRequest request)
                throws Exception {

                if (request == null
                        || request.isEmpty()) {

                        throw new IllegalArgumentException(
                                "At least one channel property is required");
                }

                ChannelEntity entity =
                        channelRepository
                                .findByName(channelName)
                                .orElseThrow(() ->
                                        new IllegalArgumentException(
                                                "Channel not found: "
                                                        + channelName));

                Object existingChannel =
                        kepwareRestClient.get()
                                .uri(uriBuilder -> uriBuilder
                                        .path(CHANNELS_PATH)
                                        .pathSegment(channelName)
                                        .build())
                                .retrieve()
                                .onStatus(
                                        HttpStatusCode::isError,
                                        handleError::handleError)
                                .body(Object.class);

                @SuppressWarnings("unchecked")
                Map<String, Object> channel =
                        (Map<String, Object>) existingChannel;

                Object projectId =
                        channel.get("PROJECT_ID");

                if (projectId == null) {
                        throw new IllegalStateException(
                                "PROJECT_ID was not returned by Kepware");
                }

                Map<String, Object> body =
                        new HashMap<>();

                body.put("PROJECT_ID", projectId);

                body.putAll(
                        request.getProperties());

                String json =
                        objectMapper.writeValueAsString(
                                body);

                Object response =
                        kepwareRestClient.put()
                                .uri(uriBuilder -> uriBuilder
                                        .path(CHANNELS_PATH)
                                        .pathSegment(channelName)
                                        .build())
                                .body(json)
                                .retrieve()
                                .onStatus(
                                        HttpStatusCode::isError,
                                        handleError::handleError)
                                .body(Object.class);

                applyDatabaseProperties(
                        entity,
                        request.getProperties());

                entity.setSyncStatus(
                        "SYNCED");

                entity.setSyncError(
                        null);

                if (response != null) {

                        String responseProjectId =
                                extractProjectId(
                                        response);

                        if (responseProjectId != null) {

                                entity.setKepwareProjectId(
                                        responseProjectId);
                        }
                }

                return channelRepository.save(
                        entity);
        }

        @Transactional
        public void deleteChannel(
                String channelName) {

                ChannelEntity entity =
                        channelRepository
                                .findByName(
                                        channelName)
                                .orElseThrow(() ->
                                        new IllegalArgumentException(
                                                "Channel not found: "
                                                        + channelName));

                kepwareRestClient.delete()
                        .uri(uriBuilder -> uriBuilder
                                .path(CHANNELS_PATH)
                                .pathSegment(channelName)
                                .build())
                        .retrieve()
                        .onStatus(
                                HttpStatusCode::isError,
                                handleError::handleError)
                        .toBodilessEntity();

                channelRepository.delete(
                        entity);
        }

        private String extractProjectId(
                Object response) {

                if (response instanceof Map<?, ?> map
                        && map.get("PROJECT_ID") != null) {

                        return String.valueOf(
                                map.get("PROJECT_ID"));
                }

                return null;
        }

        private void applyDatabaseProperties(
                ChannelEntity entity,
                Map<String, Object> properties) {

                properties.forEach((key, value) -> {

                        switch (key) {

                                case "common.ALLTYPES_NAME" ->
                                        entity.setName(
                                                String.valueOf(value));

                                case "common.ALLTYPES_DESCRIPTION" ->
                                        entity.setDescription(
                                                String.valueOf(value));

                                case "servermain.MULTIPLE_TYPES_CHANNEL_DRIVER" ->
                                        entity.setDriver(
                                                String.valueOf(value));

                                case "PROJECT_ID" ->
                                        throw new IllegalArgumentException(
                                                "PROJECT_ID cannot be updated");

                                default ->
                                        throw new IllegalArgumentException(
                                                "Property not supported: "
                                                        + key);
                        }
                });
        }
}