package com.udc.demo.dto;

public class AssetEnableResponse {

    private String assetCode;
    private String nodeId;
    private Boolean requestedEnabled;
    private Object readBackValue;
    private boolean matched;
    private String status;

    public String getAssetCode() {
        return assetCode;
    }

    public void setAssetCode(String assetCode) {
        this.assetCode = assetCode;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public Boolean getRequestedEnabled() {
        return requestedEnabled;
    }

    public void setRequestedEnabled(Boolean requestedEnabled) {
        this.requestedEnabled = requestedEnabled;
    }

    public Object getReadBackValue() {
        return readBackValue;
    }

    public void setReadBackValue(Object readBackValue) {
        this.readBackValue = readBackValue;
    }

    public boolean isMatched() {
        return matched;
    }

    public void setMatched(boolean matched) {
        this.matched = matched;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}