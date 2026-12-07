package com.udc.demo.controller;

import com.udc.demo.dto.SignalGroupDTO;
import com.udc.demo.dto.SignalGroupResponse;
import com.udc.demo.service.SignalGroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/assets/{seriesNumber}/groups")
@RequiredArgsConstructor
public class SignalGroupController {

    private final SignalGroupService signalGroupService;

    @PostMapping
    public ResponseEntity<SignalGroupResponse> createGroup(
            @PathVariable String seriesNumber,
            @Valid @RequestBody SignalGroupDTO request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(signalGroupService.createGroup(seriesNumber, request));
    }

    @PutMapping("/{groupName}")
    public ResponseEntity<SignalGroupResponse> updateGroup(
            @PathVariable String seriesNumber,
            @PathVariable String groupName,
            @Valid @RequestBody SignalGroupDTO request) {
        return ResponseEntity.ok(signalGroupService.updateGroup(seriesNumber, groupName, request));
    }

    @PutMapping
    public ResponseEntity<SignalGroupResponse> updateGroupByBody(
            @PathVariable String seriesNumber,
            @Valid @RequestBody SignalGroupDTO request) {
        return ResponseEntity.ok(signalGroupService.updateGroup(seriesNumber, null, request));
    }

    @GetMapping
    public ResponseEntity<List<SignalGroupResponse>> listGroups(
            @PathVariable String seriesNumber) {
        return ResponseEntity.ok(signalGroupService.listGroups(seriesNumber));
    }

    @GetMapping("/{groupName}")
    public ResponseEntity<SignalGroupResponse> getGroup(
            @PathVariable String seriesNumber,
            @PathVariable String groupName) {
        return ResponseEntity.ok(signalGroupService.getGroup(seriesNumber, groupName));
    }

    @DeleteMapping("/{groupName}")
    public ResponseEntity<Void> deleteGroup(
            @PathVariable String seriesNumber,
            @PathVariable String groupName) {
        signalGroupService.deleteGroup(seriesNumber, groupName);
        return ResponseEntity.noContent().build();
    }
}
