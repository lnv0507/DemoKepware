package com.udc.demo.controller;

import com.udc.demo.dto.CreateRestServerRequest;
import com.udc.demo.service.RestServerService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/iot-gateway/rest-servers")
@RequiredArgsConstructor
public class RestServerController {

    private final RestServerService restServerService;

    @PostMapping
    public ResponseEntity<Object> create(
            @RequestBody CreateRestServerRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        restServerService.createRestServer(
                                request));
    }

    @GetMapping
    public Object getAll() {

        return restServerService.getRestServers();
    }

    @GetMapping("/{serverName}")
    public Object getByName(
            @PathVariable String serverName) {

        return restServerService.getRestServer(
                serverName);
    }

    @DeleteMapping("/{serverName}")
    public ResponseEntity<Void> delete(
            @PathVariable String serverName) {

        restServerService.deleteRestServer(
                serverName);

        return ResponseEntity
                .noContent()
                .build();
    }
}