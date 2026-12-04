package com.udc.demo.service;

import com.udc.demo.dto.AssetEnableResponse;
import lombok.RequiredArgsConstructor;
import org.eclipse.milo.opcua.stack.core.UaException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AssetOpcUaService {

    private final OpcUaClientService opcUaClientService;

    public AssetEnableResponse setEnabled(
            String assetCode,
            String nodeId,
            Boolean enabled) throws UaException {

        if (assetCode == null || assetCode.isBlank()) {
            throw new IllegalArgumentException(
                    "assetCode is required");
        }

        if (nodeId == null || nodeId.isBlank()) {
            throw new IllegalArgumentException(
                    "nodeId is required");
        }

        if (enabled == null) {
            throw new IllegalArgumentException(
                    "enabled is required");
        }

        boolean readBackValue =
                opcUaClientService.writeBooleanTag(
                        nodeId,
                        enabled);

        boolean matched =
                enabled == readBackValue;

        AssetEnableResponse response =
                new AssetEnableResponse();

        response.setAssetCode(assetCode);
        response.setNodeId(nodeId);
        response.setRequestedEnabled(enabled);
        response.setReadBackValue(readBackValue);
        response.setMatched(matched);
        response.setStatus(
                matched
                        ? "CONFIRMED"
                        : "READ_BACK_MISMATCH");

        return response;
    }

    public AssetEnableResponse getEnabledState(
            String assetCode,
            String nodeId) throws UaException {

        boolean enabled =
                opcUaClientService.readBooleanTag(nodeId);

        AssetEnableResponse response =
                new AssetEnableResponse();

        response.setAssetCode(assetCode);
        response.setNodeId(nodeId);
        response.setReadBackValue(enabled);
        response.setMatched(true);
        response.setStatus("READ_COMPLETED");

        return response;
    }
}