package com.monitoring.backend.host.model;

public record HostDefinition(
        String technicalName,
        String visibleName,
        String groupName,
        String interfaceType,
        boolean useIp,
        String ip,
        String dns,
        int port,
        String description,
        boolean enabled
) {
}
