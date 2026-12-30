
package com.monitoring.backend.items.service;

import com.fasterxml.jackson.databind.JsonNode;

import com.monitoring.backend.items.model.ItemDefinition;
import com.monitoring.backend.zabbix.client.ZabbixApiClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ItemSyncService {

    private static final Logger log =
            LoggerFactory.getLogger(ItemSyncService.class);

    private final ZabbixApiClient zabbixApiClient;

    public ItemSyncService(ZabbixApiClient zabbixApiClient) {
        this.zabbixApiClient = zabbixApiClient;
    }

    public void synchronizeItems(
            List<ItemDefinition> definitions,
            boolean dryRun) {

        if (definitions.isEmpty()) {
            log.info("No item definitions found in XML.");
            return;
        }

        // Step 1: Collect host technical names.

        List<String> hostNames = definitions.stream()
                .map(ItemDefinition::hostTechnicalName)
                .distinct()
                .toList();

        // Step 2: Fetch host IDs and agent interfaces.

        Map<String, HostInfo> hosts = getHosts(hostNames);

        List<String> missingHosts = hostNames.stream()
                .filter(host -> !hosts.containsKey(host))
                .toList();

        if (!missingHosts.isEmpty()) {
            throw new IllegalStateException(
                    "Hosts not found in Zabbix: " + missingHosts
            );
        }

        int created = 0;
        int skipped = 0;

        // Step 3: Process each item.

        for (ItemDefinition definition : definitions) {

            HostInfo host = hosts.get(
                    definition.hostTechnicalName());

            if (host.interfaceId() == null) {
                throw new IllegalStateException(
                        "Agent interface not found for host: "
                                + definition.hostTechnicalName());
            }

            // Step 4: Get existing items for this host.

            Map<String, String> existingItems =
                    getExistingItems(host.hostId());

            // Step 5: Compare using item key.

            if (existingItems.containsKey(definition.key())) {

                log.info(
                        "Item already exists. Skipping: {} (ID: {})",
                        definition.key(),
                        existingItems.get(definition.key())
                );

                skipped++;
                continue;
            }

            // Step 6: Dry run.

            if (dryRun) {

                log.info(
                        "[DRY RUN] Item would be created: {} on {}",
                        definition.key(),
                        definition.hostTechnicalName()
                );

                created++;
                continue;
            }

            // Step 7: Create missing item.

            createItem(definition, host);

            created++;
        }

        log.info(
                "Item synchronisation completed. Created/planned: {}, Skipped: {}",
                created,
                skipped
        );
    }

    private Map<String, HostInfo> getHosts(
            List<String> hostNames) {

        Map<String, Object> params = Map.of(
                "output", List.of("hostid", "host"),
                "filter", Map.of("host", hostNames),
                "selectInterfaces", List.of(
                        "interfaceid",
                        "type",
                        "main"
                )
        );

        JsonNode result =
                zabbixApiClient.call("host.get", params);

        Map<String, HostInfo> hosts = new HashMap<>();

        for (JsonNode host : result) {

            String name = host.path("host").asText();
            String hostId = host.path("hostid").asText();

            String interfaceId = null;

            JsonNode interfaces = host.path("interfaces");

            // Find main Zabbix agent interface.
            for (JsonNode iface : interfaces) {

                int type = iface.path("type").asInt();
                int main = iface.path("main").asInt();

                // type 1 = Agent, main 1 = Main interface.
                if (type == 1 && main == 1) {

                    interfaceId =
                            iface.path("interfaceid").asText();

                    break;
                }
            }

            hosts.put(
                    name,
                    new HostInfo(hostId, interfaceId)
            );
        }

        return hosts;
    }

    private Map<String, String> getExistingItems(
            String hostId) {

        Map<String, Object> params = Map.of(
                "output",
                List.of("itemid", "name", "key_", "status"),
                "hostids",
                List.of(hostId)
        );

        JsonNode result =
                zabbixApiClient.call("item.get", params);

        Map<String, String> items = new HashMap<>();

        for (JsonNode item : result) {

            String key = item.path("key_").asText();

            String itemId = item.path("itemid").asText();

            items.put(key, itemId);
        }

        return items;
    }

    private void createItem(
            ItemDefinition definition,
            HostInfo host) {

        Map<String, Object> params = new HashMap<>();

        params.put("hostid", host.hostId());
        params.put("interfaceid", host.interfaceId());

        params.put("name", definition.name());
        params.put("key_", definition.key());

        params.put("type", definition.type());
        params.put("value_type", definition.valueType());

        params.put("delay", definition.delay());
        params.put("history", definition.history());
        params.put("trends", definition.trends());

        params.put("description", definition.description());

        // Zabbix status:
        // 0 = Enabled
        // 1 = Disabled

        params.put(
                "status",
                definition.enabled() ? 0 : 1
        );

        JsonNode result =
                zabbixApiClient.call("item.create", params);

        JsonNode itemIds = result.path("itemids");

        if (!itemIds.isArray() || itemIds.isEmpty()) {

            throw new IllegalStateException(
                    "Zabbix did not return an item ID for: "
                            + definition.key()
            );
        }

        log.info(
                "Successfully created item: {} (ID: {})",
                definition.key(),
                itemIds.get(0).asText()
        );
    }

    private record HostInfo(
            String hostId,
            String interfaceId
    ) {
    }
}

