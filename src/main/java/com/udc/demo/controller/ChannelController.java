package com.udc.demo.controller;

import com.udc.demo.dto.CreateChannelRequest;
import com.udc.demo.dto.UpdateChannelRequest;
import com.udc.demo.service.ChannelService;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/channels")
@RequiredArgsConstructor
public class ChannelController {

        private final ChannelService channelService;

        @GetMapping
        public ResponseEntity<Object> getChannels() {
                return ResponseEntity.ok(
                                channelService.getChannels());
        }

        @GetMapping("/{channelName}")
        public ResponseEntity<Object> getChannel(
                        @PathVariable String channelName) {

                return ResponseEntity.ok(
                                channelService.getChannel(channelName));
        }

        @PostMapping
        public ResponseEntity<Object> createChannel(
                        @Validated @RequestBody CreateChannelRequest request) throws Exception {

                Object response = channelService.createChannel(request);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(response);
        }

        @PutMapping("/{channelName}")
        public ResponseEntity<Object> updateChannel(
                        @PathVariable String channelName,
                        @RequestBody UpdateChannelRequest request) throws Exception {
                Object response = channelService.updateChannel(channelName, request);

                return ResponseEntity.status(HttpStatus.OK)
                                .body(response);
        }

        @DeleteMapping("/{channelName}")
        public ResponseEntity<Void> deleteChannel(
                        @PathVariable String channelName) {

                channelService.deleteChannel(channelName);
                return ResponseEntity.noContent().build();
        }
}