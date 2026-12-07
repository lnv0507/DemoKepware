package com.udc.demo.controller;

import com.udc.demo.dto.AssetDTO;
import com.udc.demo.dto.DeviceResponse;
import com.udc.demo.service.AssetService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/assets")
@RequiredArgsConstructor
public class AssetController {

    private final AssetService assetService;

    @PostMapping
    public ResponseEntity<DeviceResponse> registerAsset(
            @Valid @RequestBody AssetDTO request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(assetService.registerAsset(request));
    }

    @PutMapping("/{seriesNumber}")
    public ResponseEntity<DeviceResponse> updateAsset(
            @PathVariable String seriesNumber,
            @Valid @RequestBody AssetDTO request) {
        return ResponseEntity.ok(assetService.updateAsset(seriesNumber, request));
    }

    @PutMapping
    public ResponseEntity<DeviceResponse> updateAssetByBody(
            @Valid @RequestBody AssetDTO request) {
        return ResponseEntity.ok(assetService.updateAsset(request.getSeriesNumber(), request));
    }

    @GetMapping
    public ResponseEntity<List<DeviceResponse>> listAssets(
            @RequestParam(required = false) String channelName) {
        return ResponseEntity.ok(assetService.listAssets(channelName));
    }

    @GetMapping("/{seriesNumber}")
    public ResponseEntity<DeviceResponse> getAsset(
            @PathVariable String seriesNumber) {
        return ResponseEntity.ok(assetService.getAsset(seriesNumber));
    }

    @DeleteMapping("/{seriesNumber}")
    public ResponseEntity<Void> deleteAsset(
            @PathVariable String seriesNumber) {
        assetService.deleteAsset(seriesNumber);
        return ResponseEntity.noContent().build();
    }
}
