package com.udc.demo.controller;

import com.udc.demo.dto.AssetRequest;
import com.udc.demo.dto.DeviceResponse;
import com.udc.demo.service.AssetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assets")
@RequiredArgsConstructor
public class AssetController {

    private final AssetService assetService;

    @PostMapping
    public ResponseEntity<DeviceResponse> registerAsset(
            @RequestBody AssetRequest request)
            throws Exception {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        assetService.registerAsset(
                                request));
    }

    @PutMapping("/{assetCode}")
    public ResponseEntity<DeviceResponse> updateAsset(
            @PathVariable String assetCode,
            @RequestBody AssetRequest request)
            throws Exception {

        return ResponseEntity.ok(
                assetService.updateAsset(
                        assetCode,
                        request));
    }

    @DeleteMapping("/{channelName}/{assetCode}")
    public ResponseEntity<Void> deleteAsset(
            @PathVariable String channelName,
            @PathVariable String assetCode) {

        assetService.deleteAsset(
                channelName,
                assetCode);

        return ResponseEntity.noContent().build();
    }
}