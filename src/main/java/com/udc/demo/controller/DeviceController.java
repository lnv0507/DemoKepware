package com.udc.demo.controller;

import com.udc.demo.dto.CreateDeviceRequest;
import com.udc.demo.dto.UpdateDeviceRequest;
import com.udc.demo.service.DeviceService;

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
@RequestMapping("/api/channels/{channelName}/devices")
@RequiredArgsConstructor
@Validated
public class DeviceController {

        private final DeviceService deviceService;

        @GetMapping
        public ResponseEntity<Object> getDevices(
                        @PathVariable String channelName) {

                return ResponseEntity.ok(
                                deviceService.getDevices(channelName));
        }

        @GetMapping("/{deviceName}")
        public ResponseEntity<Object> getDevice(
                        @PathVariable String channelName,
                        @PathVariable String deviceName) {

                return ResponseEntity.ok(
                                deviceService.getDevice(
                                                channelName,
                                                deviceName));
        }

        @PostMapping
        public ResponseEntity<Object> createDevice(
                        @PathVariable String channelName,
                        @Validated @RequestBody CreateDeviceRequest request)
                        throws Exception {

                Object response = deviceService.createDevice(
                                channelName,
                                request);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(response);
        }

        @PutMapping("/{deviceName}")
        public ResponseEntity<Object> updateDevice(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @RequestBody UpdateDeviceRequest request)
                        throws Exception {

                Object response = deviceService.updateDevice(
                                channelName,
                                deviceName,
                                request);

                return ResponseEntity.ok(response);
        }

        @DeleteMapping("/{deviceName}")
        public ResponseEntity<Void> deleteDevice(
                        @PathVariable String channelName,
                        @PathVariable String deviceName) {

                deviceService.deleteDevice(
                                channelName,
                                deviceName);

                return ResponseEntity.noContent().build();
        }
}