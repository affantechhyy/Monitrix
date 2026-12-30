package com.monitoring.backend.dto;

import java.util.List;

public record HostDTO(
        String hostId,
        String technicalName,
        String visibleName,
        String description,
        String status,
        String statusLabel,
        // Passive agent interface availability
        String agentAvailability,
        String agentAvailabilityLabel,
        String agentAvailabilityColor,

        // Active agent checks availability
        String activeAgentAvailability,
        String activeAgentAvailabilityLabel,
        String activeAgentAvailabilityColor,

        List<HostInterfaceDTO> interfaces,
        List<HostGroupDTO> groups
) {
}