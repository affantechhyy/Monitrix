package com.monitoring.backend.host.service;

import com.fasterxml.jackson.databind.JsonNode;

import com.monitoring.backend.host.model.HostDefinition;
import com.monitoring.backend.zabbix.client.ZabbixApiClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class HostSyncService {
    private static final Logger log = LoggerFactory.getLogger(HostSyncService.class);

    private final ZabbixApiClient zabbixApiClient;

    public HostSyncService(ZabbixApiClient zabbixApiClient) {
        this.zabbixApiClient = zabbixApiClient;
    }

    public void synchronizeHosts(List<HostDefinition> definitions, boolean dryRun) {

        if (definitions.isEmpty()) {
            log.info("No host definitions found in XML.");
            return;
        }

        // Step 1: Collect technical host names from XML
        List<String> technicalNames = definitions.stream()
                .map(HostDefinition::technicalName)
                .distinct()
                .toList();

        // Step 2: Fetch matching existing hosts from Zabbix
        log.info("Fetching existing hosts from Zabbix...");

        Map<String, String> existingHosts = getExistingHosts(technicalNames);

        log.info("Existing matching hosts: {}", existingHosts.size());

        // Step 3: Fetch all required host groups
        List<String> groupNames = definitions.stream()
                .map(HostDefinition::groupName)
                .distinct()
                .toList();

        Map<String, String> groupIds = getHostGroupIds(groupNames);

        // Step 4: Validate all groups before modifying Zabbix
        List<String> missingGroups = groupNames.stream()
                .filter(group -> !groupIds.containsKey(group))
                .toList();

        if (!missingGroups.isEmpty()) {
            throw new IllegalStateException(
                    "These host groups do not exist in Zabbix: "  + missingGroups + ". Create them before running host sync."
            );
        }

        int created = 0;
        int skipped = 0;

        // Step 5: Compare and create missing hosts
        for (HostDefinition definition : definitions) {

            String technicalName = definition.technicalName();

            if (existingHosts.containsKey(technicalName)) {

                log.info( "Host already exists. Skipping creation: {} (ID: {})",
                        technicalName,  existingHosts.get(technicalName));
                skipped++;
                continue;
            }

            String groupId = groupIds.get(definition.groupName());

            if (dryRun) {
                log.info( "[DRY RUN] Host would be created: {}",technicalName);
                created++;
                continue;
            }

            createHost(definition, groupId);
            created++;
        }

        log.info(  "Host synchronisation completed. Created/planned: {}, Skipped: {}",
                created,   skipped);
    }

    private Map<String, String> getExistingHosts( List<String> technicalNames) {

        Map<String, Object> params = Map.of(
                "output", List.of("hostid", "host", "name", "status"),
                "filter", Map.of("host", technicalNames)
        );

        JsonNode result = zabbixApiClient.call("host.get", params);

        Map<String, String> existingHosts = new HashMap<>();

        for (JsonNode host : result) {

            String technicalName = host.path("host").asText();
            String hostId = host.path("hostid").asText();

            existingHosts.put(technicalName, hostId);
        }

        return existingHosts;
    }

    private Map<String, String> getHostGroupIds( List<String> groupNames) {

        Map<String, Object> params = Map.of(
                "output",
                List.of("groupid", "name"),

                "filter",
                Map.of("name", groupNames)
        );

        JsonNode result =  zabbixApiClient.call("hostgroup.get", params);

        Map<String, String> groupIds = new HashMap<>();

        for (JsonNode group : result) {

            String name = group.path("name").asText();
            String groupId = group.path("groupid").asText();

            groupIds.put(name, groupId);
        }

        return groupIds;
    }

    private void createHost( HostDefinition definition, String groupId) {
        // Zabbix agent interface:
        // type 1 = Agent
        // main 1 = Main interface
        // useip 1 = Use IP
        // useip 0 = Use DNS

        Map<String, Object> agentInterface = Map.of(
                "type", 1,
                "main", 1,
                "useip", definition.useIp() ? 1 : 0,
                "ip", definition.ip(),
                "dns", definition.dns(),
                "port", String.valueOf(definition.port())
        );

        Map<String, Object> hostParams = Map.of(
                "host", definition.technicalName(),
                "name", definition.visibleName(),

                "groups",
                List.of(Map.of("groupid", groupId)),

                "interfaces",
                List.of(agentInterface),

                "description",
                definition.description(),

                // Zabbix status:
                // 0 = Monitored
                // 1 = Not monitored
                "status",
                definition.enabled() ? 0 : 1
        );

        JsonNode result = zabbixApiClient.call("host.create", hostParams);

        JsonNode hostIds = result.path("hostids");

        if (!hostIds.isArray() || hostIds.isEmpty()) {
            throw new IllegalStateException(  "Zabbix did not return a host ID for " + definition.technicalName()
            );
        }

        log.info(  "Successfully created host: {} (ID: {})",
                definition.technicalName(), hostIds.get(0).asText()
        );
    }
}
