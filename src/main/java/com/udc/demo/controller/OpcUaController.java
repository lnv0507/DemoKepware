package com.udc.demo.controller;

import com.udc.demo.dto.WriteTagRequest;
import com.udc.demo.service.OpcUaClientService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/opcua")
public class OpcUaController {

    private final OpcUaClientService opcUaClientService;

    public OpcUaController(
            OpcUaClientService opcUaClientService) {

        this.opcUaClientService =
                opcUaClientService;
    }

    @GetMapping("/read")
    public ResponseEntity<Map<String, Object>> read(
            @RequestParam String nodeId)
            throws Exception {

        Object value =
                opcUaClientService.readTag(
                        nodeId);

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("nodeId", nodeId);
        response.put("value", value);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/write")
    public ResponseEntity<Map<String, Object>> write(
            @RequestBody WriteTagRequest request)
            throws Exception {

        Object readBackValue =
                opcUaClientService.writeTag(
                        request.getNodeId(),
                        request.getValue(),
                        request.getDataType());

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put(
                "nodeId",
                request.getNodeId());

        response.put(
                "requestedValue",
                request.getValue());

        response.put(
                "dataType",
                request.getDataType());

        response.put(
                "readBackValue",
                readBackValue);

        response.put(
                "status",
                "WRITE_COMPLETED");

        return ResponseEntity.ok(response);
    }
}