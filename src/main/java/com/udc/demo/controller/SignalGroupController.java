package com.udc.demo.controller;

import com.udc.demo.dto.SignalGroupRequest;
import com.udc.demo.service.SignalGroupService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assets")
@RequiredArgsConstructor
public class SignalGroupController {

    private final SignalGroupService signalGroupService;

    @PostMapping("/{channelName}/{deviceName}/groups")
    public ResponseEntity<Object> createGroup(
            @PathVariable String channelName,
            @PathVariable String deviceName,
            @RequestBody SignalGroupRequest request)
            throws Exception {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        signalGroupService.createGroup(
                                channelName,
                                deviceName,
                                request));
    }

    @GetMapping("/{channelName}/{deviceName}/groups")
    public ResponseEntity<Object> getGroups(
            @PathVariable String channelName,
            @PathVariable String deviceName) {

        return ResponseEntity.ok(
                signalGroupService.getGroups(
                        channelName,
                        deviceName));
    }

    @PutMapping("/{channelName}/{deviceName}/groups/{groupName}")
    public ResponseEntity<Object> updateGroup(
            @PathVariable String channelName,
            @PathVariable String deviceName,
            @PathVariable String groupName,
            @RequestBody SignalGroupRequest request)
            throws Exception {

        return ResponseEntity.ok(
                signalGroupService.updateGroup(
                        channelName,
                        deviceName,
                        groupName,
                        request));
    }

    @DeleteMapping("/{channelName}/{deviceName}/groups/{groupName}")
    public ResponseEntity<Void> deleteGroup(
            @PathVariable String channelName,
            @PathVariable String deviceName,
            @PathVariable String groupName) {

        signalGroupService.deleteGroup(
                channelName,
                deviceName,
                groupName);

        return ResponseEntity
                .noContent()
                .build();
    }
}