
package com.monitoring.backend.host.service;

import com.fasterxml.jackson.databind.JsonNode;

import com.monitoring.backend.dto.HostDTO;
import com.monitoring.backend.dto.HostGroupDTO;
import com.monitoring.backend.dto.HostInterfaceDTO;

import com.monitoring.backend.zabbix.client.ZabbixApiClient;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HostQueryService {

    private final ZabbixApiClient zabbixApiClient;

    public HostQueryService(ZabbixApiClient zabbixApiClient) {
        this.zabbixApiClient = zabbixApiClient;
    }

    public List<HostDTO> getAllHosts() {

        Map<String, Object> params = new LinkedHashMap<>();

        params.put("output", List.of(
                "hostid",
                "host",
                "name",
                "description",
                "status",
                "active_available"
        ));

        // Retrieves interface availability and error information too.
        params.put("selectInterfaces", "extend");

        params.put("selectHostGroups", "extend");

        params.put("sortfield", "name");
        params.put("sortorder", "ASC");

        JsonNode result =
                zabbixApiClient.call("host.get", params);

        if (!result.isArray()) {
            throw new IllegalStateException(
                    "Invalid response received from Zabbix host.get");
        }

        List<HostDTO> hosts = new ArrayList<>();

        for (JsonNode host : result) {

            String hostId = host.path("hostid").asText();
            String technicalName = host.path("host").asText();
            String visibleName = host.path("name").asText();
            String description = host.path("description").asText();

            String status = host.path("status").asText();

            String statusLabel = getHostStatusLabel(status);

            String activeAvailable =
                    host.path("active_available").asText("0");

            String activeLabel =
                    getAvailabilityLabel(activeAvailable);

            String activeColor =
                    getAvailabilityColor(activeAvailable);

            List<HostInterfaceDTO> interfaces =
                    parseInterfaces(host.path("interfaces"));

            List<HostGroupDTO> groups =
                    parseGroups(host.path("hostgroups"));

            // Derive the main passive Agent interface availability.
            // If no Agent interface exists, fall back to active checks.
            String agentAvailability =
                    getAgentAvailability(interfaces, activeAvailable);

            String agentLabel =
                    getAvailabilityLabel(agentAvailability);

            String agentColor =
                    getAvailabilityColor(agentAvailability);

            hosts.add(new HostDTO(
                    hostId,
                    technicalName,
                    visibleName,
                    description,
                    status,
                    statusLabel,
                    agentAvailability,
                    agentLabel,
                    agentColor,
                    activeAvailable,
                    activeLabel,
                    activeColor,
                    interfaces,
                    groups
            ));
        }

        return List.copyOf(hosts);
    }

    private List<HostInterfaceDTO> parseInterfaces(
            JsonNode interfacesNode) {

        List<HostInterfaceDTO> interfaces = new ArrayList<>();

        if (!interfacesNode.isArray()) {
            return interfaces;
        }

        for (JsonNode node : interfacesNode) {

            String type = node.path("type").asText();
            String available = node.path("available").asText("0");

            interfaces.add(new HostInterfaceDTO(
                    node.path("interfaceid").asText(),
                    type,
                    getInterfaceTypeName(type),
                    node.path("main").asText(),
                    node.path("useip").asText(),
                    node.path("ip").asText(),
                    node.path("dns").asText(),
                    node.path("port").asText(),
                    available,
                    getAvailabilityLabel(available),
                    getAvailabilityColor(available),
                    node.path("error").asText()
            ));
        }

        return List.copyOf(interfaces);
    }

    private List<HostGroupDTO> parseGroups(JsonNode groupsNode) {

        List<HostGroupDTO> groups = new ArrayList<>();

        if (groupsNode.isArray()) {

            for (JsonNode node : groupsNode) {

                groups.add(new HostGroupDTO(
                        node.path("groupid").asText(),
                        node.path("name").asText()
                ));
            }
        }

        return List.copyOf(groups);
    }

    private String getAgentAvailability(
            List<HostInterfaceDTO> interfaces,
            String activeAvailable) {

        // Find the primary Agent interface.
        HostInterfaceDTO primaryAgent = interfaces.stream()
                .filter(i -> "1".equals(i.type()))
                .filter(i -> "1".equals(i.main()))
                .findFirst()
                .orElseGet(() -> interfaces.stream()
                        .filter(i -> "1".equals(i.type()))
                        .findFirst()
                        .orElse(null));

        if (primaryAgent != null) {
            return primaryAgent.available();
        }

        // For hosts without a passive Agent interface,
        // use active agent availability.
        return activeAvailable;
    }

    private String getHostStatusLabel(String status) {

        return switch (status) {
            case "0" -> "ENABLED";
            case "1" -> "DISABLED";
            default -> "UNKNOWN";
        };
    }

    private String getAvailabilityLabel(String availability) {

        return switch (availability) {
            case "0" -> "UNKNOWN";
            case "1" -> "AVAILABLE";
            case "2" -> "UNAVAILABLE";
            default -> "UNKNOWN";
        };
    }

    private String getAvailabilityColor(String availability) {

        return switch (availability) {
            case "1" -> "GREEN";
            case "2" -> "RED";
            default -> "GREY";
        };
    }

    private String getInterfaceTypeName(String type) {

        return switch (type) {
            case "1" -> "AGENT";
            case "2" -> "SNMP";
            case "3" -> "IPMI";
            case "4" -> "JMX";
            default -> "UNKNOWN";
        };
    }
}
