package com.udc.demo.controller;

import com.udc.demo.dto.CreateTagGroupRequest;
import com.udc.demo.dto.UpdateKepwareResourceRequest;
import com.udc.demo.service.TagGroupService;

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
                + "/devices/{deviceName}"
                + "/signal-groups")
@RequiredArgsConstructor
public class TagGroupController {

        private final TagGroupService tagGroupService;

        @GetMapping
        public ResponseEntity<Object> getGroups(
                        @PathVariable String channelName,
                        @PathVariable String deviceName) {

                return ResponseEntity.ok(
                                tagGroupService.getTagGroups(
                                                channelName,
                                                deviceName));
        }

        @GetMapping("/{groupName}")
        public ResponseEntity<Object> getGroup(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName) {

                return ResponseEntity.ok(
                                tagGroupService.getTagGroup(
                                                channelName,
                                                deviceName,
                                                groupName));
        }

        @PostMapping
        public ResponseEntity<Object> createGroup(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @Validated @RequestBody CreateTagGroupRequest request) {

                Object response = tagGroupService.createTagGroup(
                                channelName,
                                deviceName,
                                request);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(response);
        }

        @PutMapping("/{groupName}")
        public ResponseEntity<Object> updateGroup(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName,
                        @RequestBody UpdateKepwareResourceRequest request) {

                return ResponseEntity.ok(
                                tagGroupService.updateTagGroup(
                                                channelName,
                                                deviceName,
                                                groupName,
                                                request));
        }

        @DeleteMapping("/{groupName}")
        public ResponseEntity<Void> deleteGroup(
                        @PathVariable String channelName,
                        @PathVariable String deviceName,
                        @PathVariable String groupName) {

                tagGroupService.deleteTagGroup(
                                channelName,
                                deviceName,
                                groupName);

                return ResponseEntity.noContent().build();
        }
}