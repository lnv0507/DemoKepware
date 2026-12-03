package com.udc.demo.controller;

import com.udc.demo.dto.AssetEnableRequest;
import com.udc.demo.dto.AssetEnableResponse;
import com.udc.demo.service.AssetOpcUaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assets/{assetCode}/opcua")
public class AssetOpcUaController {

    private final AssetOpcUaService assetOpcUaService;

    public AssetOpcUaController(
            AssetOpcUaService assetOpcUaService) {
        this.assetOpcUaService = assetOpcUaService;
    }

    @PutMapping("/enabled")
    public ResponseEntity<AssetEnableResponse> setEnabled(
            @PathVariable String assetCode,
            @RequestBody AssetEnableRequest request)
            throws Exception {

        AssetEnableResponse response =
                assetOpcUaService.setEnabled(
                        assetCode,
                        request.getNodeId(),
                        request.getEnabled());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/enabled")
    public ResponseEntity<AssetEnableResponse> getEnabledState(
            @PathVariable String assetCode,
            @RequestParam String nodeId)
            throws Exception {

        return ResponseEntity.ok(
                assetOpcUaService.getEnabledState(
                        assetCode,
                        nodeId));
    }
}