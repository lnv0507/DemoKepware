package com.udc.demo.dto.mqtt;

public enum MqttPublishMode {
    CYCLE(0),
    ON_CHANGE(1);

    private final int kepwareValue;

    MqttPublishMode(int kepwareValue) {
        this.kepwareValue = kepwareValue;
    }

    public int getKepwareValue() {
        return kepwareValue;
    }
}
