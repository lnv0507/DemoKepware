package com.udc.demo.controller;

import com.udc.demo.dto.CreateSignalRequest;
import com.udc.demo.dto.UpdateKepwareResourceRequest;
import com.udc.demo.service.SignalService;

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
@RequestMapping("/api/channels/{channelName}"
                + "/devices/{deviceName}")
@RequiredArgsConstructor
public class SignalController {

        private final SignalService signalService;

        /*
         * Signals directly under device.
         */

        @GetMapping("/signals")
        public ResponseEntity<Object> getDeviceSignals(
                        @PathVariable String channelName,
                        @PathVariable String deviceName) {

                return ResponseEntity.ok(
                                signalService.getSignals(
                                                channelName,
                                                deviceName,
                                                null));
        }

        @PostMapping("/signals")
        public ResponseEntity<Object> createDeviceSignal(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @Validated @RequestBody CreateSignalRequest request) {

                Object response = signalService.createSignal(
                                channelName,
                                deviceName,
                                null,
                                request);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(response);
        }

        /*
         * Signals inside group.
         */

        @GetMapping("/signal-groups/{groupName}/signals")
        public ResponseEntity<Object> getGroupSignals(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName) {

                return ResponseEntity.ok(
                                signalService.getSignals(
                                                channelName,
                                                deviceName,
                                                groupName));
        }

        @GetMapping("/signal-groups/{groupName}"
                        + "/signals/{signalName}")
        public ResponseEntity<Object> getGroupSignal(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName,
                        @PathVariable String signalName) {

                return ResponseEntity.ok(
                                signalService.getSignal(
                                                channelName,
                                                deviceName,
                                                groupName,
                                                signalName));
        }

        @PostMapping("/signal-groups/{groupName}/signals")
        public ResponseEntity<Object> createGroupSignal(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName,
                        @Validated @RequestBody CreateSignalRequest request) {

                Object response = signalService.createSignal(
                                channelName,
                                deviceName,
                                groupName,
                                request);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(response);
        }

        @PutMapping("/signal-groups/{groupName}"
                        + "/signals/{signalName}")
        public ResponseEntity<Object> updateGroupSignal(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName,
                        @PathVariable String signalName,
                        @RequestBody UpdateKepwareResourceRequest request) {

                return ResponseEntity.ok(
                                signalService.updateSignal(
                                                channelName,
                                                deviceName,
                                                groupName,
                                                signalName,
                                                request));
        }

        @DeleteMapping("/signal-groups/{groupName}"
                        + "/signals/{signalName}")
        public ResponseEntity<Void> deleteGroupSignal(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName,
                        @PathVariable String signalName) {

                signalService.deleteSignal(
                                channelName,
                                deviceName,
                                groupName,
                                signalName);

                return ResponseEntity.noContent().build();
        }
}