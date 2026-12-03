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

    public static String signal(
            String channelName,
            String deviceName,
            String groupName,
            String signalName) {

        return normalize(channelName)
                + "::"
                + normalize(deviceName)
                + "::"
                + normalize(groupName)
                + "::"
                + normalize(signalName);
    }

    public static String tagPath(
            String tagPath) {

        return normalize(tagPath);
    }

    private static String normalize(
            String value) {

        return value == null
                ? ""
                : value.trim().toLowerCase();
    }
}