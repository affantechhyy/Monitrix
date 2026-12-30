package com.monitoring.backend.dto;

public record HostInterfaceDTO(
        String interfaceId,
        String type,
        String typeName,
        String main,
        String useIp,
        String ip,
        String dns,
        String port,
        String available,
        String availabilityLabel,
        String availabilityColor,
        String error
) {
}
