package com.udc.demo.cache;

public final class CacheKeys {

    private CacheKeys() {
    }

    public static String channel(
            String channelName) {

        return normalize(channelName);
    }

    public static String device(
            String channelName,
            String deviceName) {

        return normalize(channelName)
                + "::"
                + normalize(deviceName);
    }

    private static String normalize(
            String value) {

        return value == null
                ? ""
                : value.trim().toLowerCase();
    }
}