package com.monitoring.backend.items.model;

public record ItemDefinition(
        String hostTechnicalName,
        String name,
        String key,
        int type,
        int valueType,
        String delay,
        String history,
        String trends,
        String description,
        boolean enabled
) {
}
