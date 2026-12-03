package com.udc.demo.service;

import com.udc.demo.dto.alert.LatestSignalValue;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LatestSignalValueService {

    private final Map<UUID, LatestSignalValue> latestValues =
            new ConcurrentHashMap<>();

    public void update(LatestSignalValue value) {
        latestValues.compute(
                value.signalId(),
                (signalId, current) -> {
                    if (current == null) {
                        return value;
                    }

                    if (value.sourceTimestamp() == null) {
                        return current;
                    }

                    if (current.sourceTimestamp() == null
                            || value.sourceTimestamp()
                            .isAfter(
                                    current.sourceTimestamp()
                            )) {
                        return value;
                    }

                    return current;
                }
        );
    }

    public LatestSignalValue get(UUID signalId) {
        return latestValues.get(signalId);
    }
}