
package com.monitoring.backend.items.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.monitoring.backend.zabbix.client.ZabbixApiClient;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ItemQueryService {

    private final ZabbixApiClient zabbixApiClient;
    private final ObjectMapper objectMapper;

    public ItemQueryService(
            ZabbixApiClient zabbixApiClient,
            ObjectMapper objectMapper) {

        this.zabbixApiClient = zabbixApiClient;
        this.objectMapper = objectMapper;
    }

    public List<JsonNode> getItems(
            String hostId,
            String search,
            String status,
            String type,
            String valueType) {

        if (hostId == null || hostId.isBlank()) {
            throw new IllegalArgumentException("Host ID is required");
        }

        // Parameters for Zabbix item.get API
        Map<String, Object> params = Map.of(
                "hostids", hostId,
                "output", new String[]{
                        "itemid",
                        "hostid",
                        "name",
                        "key_",
                        "type",
                        "value_type",
                        "delay",
                        "history",
                        "trends",
                        "status",
                        "state",
                        "error",
                        "lastvalue",
                        "lastclock",
                        "units",
                        "description"
                },
                "sortfield", "name"
        );

        // Fetch all items belonging to the selected host
        JsonNode result = zabbixApiClient.call("item.get", params);

        List<JsonNode> items = new ArrayList<>();

        if (result == null || !result.isArray()) {
            return items;
        }

        // Apply optional filters
        for (JsonNode item : result) {

            // Search by item name or item key
            if (search != null && !search.isBlank()) {

                String name = item.path("name").asText("");
                String key = item.path("key_").asText("");

                String keyword = search.toLowerCase();

                if (!name.toLowerCase().contains(keyword)
                        && !key.toLowerCase().contains(keyword)) {
                    continue;
                }
            }

            // Filter by status: 0 = enabled, 1 = disabled
            if (status != null && !status.isBlank()) {
                if (!item.path("status").asText().equals(status)) {
                    continue;
                }
            }

            // Filter by item type
            if (type != null && !type.isBlank()) {
                if (!item.path("type").asText().equals(type)) {
                    continue;
                }
            }

            // Filter by value type
            if (valueType != null && !valueType.isBlank()) {
                if (!item.path("value_type").asText().equals(valueType)) {
                    continue;
                }
            }

            items.add(item);
        }

        return items;
    }
}

