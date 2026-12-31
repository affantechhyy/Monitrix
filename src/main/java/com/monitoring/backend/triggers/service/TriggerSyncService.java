package com.monitoring.backend.triggers.service;

import com.fasterxml.jackson.databind.JsonNode;

import com.monitoring.backend.triggers.model.TriggerDefinition;
import com.monitoring.backend.zabbix.client.ZabbixApiClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class TriggerSyncService {

    private static final Logger log =
            LoggerFactory.getLogger(TriggerSyncService.class);

    private static final String MANAGED_BY =
            "monitoring-backend";

    private final ZabbixApiClient zabbixApiClient;

    public TriggerSyncService(ZabbixApiClient zabbixApiClient) {
        this.zabbixApiClient = zabbixApiClient;
    }

    public void synchronizeTriggers(
            List<TriggerDefinition> definitions,
            boolean dryRun) {

        if (definitions.isEmpty()) {
            log.info("No trigger definitions found in XML.");
            return;
        }

        log.info("Fetching existing triggers from Zabbix...");

        Map<String, JsonNode> existingTriggers =
                getExistingManagedTriggers();

        int created = 0;
        int skipped = 0;

        for (TriggerDefinition definition : definitions) {

            String configId = definition.configId();

            // Check application-managed trigger by config ID.
            if (existingTriggers.containsKey(configId)) {

                log.info(
                        "Trigger already exists. Skipping: {}",
                        configId
                );

                skipped++;
                continue;
            }

            // Avoid duplicating an identical trigger created manually.
            if (hasIdenticalExistingTrigger(
                    definition, existingTriggers.values())) {

                log.info(
                        "Identical trigger already exists in Zabbix. "
                                + "Skipping: {}",
                        definition.description()
                );

                skipped++;
                continue;
            }

            if (dryRun) {

                log.info(
                        "[DRY RUN] Trigger would be created: {}",
                        definition.description()
                );

                created++;
                continue;
            }

            createTrigger(definition);

            created++;
        }

        log.info(
                "Trigger synchronisation completed. "
                        + "Created/planned: {}, Skipped: {}",
                created,
                skipped
        );
    }

    private Map<String, JsonNode> getExistingManagedTriggers() {

        Map<String, Object> params = new LinkedHashMap<>();

        params.put("output", List.of(
                "triggerid",
                "description",
                "expression",
                "priority",
                "status"
        ));

        params.put("selectTags", "extend");

        params.put("expandExpression", true);

        JsonNode result =
                zabbixApiClient.call("trigger.get", params);

        if (!result.isArray()) {
            throw new IllegalStateException(
                    "Invalid response received from trigger.get");
        }

        Map<String, JsonNode> managedTriggers = new HashMap<>();

        for (JsonNode trigger : result) {

            String configId = null;

            JsonNode tags = trigger.path("tags");

            if (!tags.isArray()) {
                continue;
            }

            boolean managedByApplication = false;

            for (JsonNode tag : tags) {

                String tagName = tag.path("tag").asText();
                String tagValue = tag.path("value").asText();

                if ("managed_by".equals(tagName)
                        && MANAGED_BY.equals(tagValue)) {

                    managedByApplication = true;
                }

                if ("config_id".equals(tagName)) {
                    configId = tagValue;
                }
            }

            if (managedByApplication && configId != null) {
                managedTriggers.put(configId, trigger);
            }
        }

        log.info(
                "Existing application-managed triggers: {}",
                managedTriggers.size()
        );

        return managedTriggers;
    }

    private boolean hasIdenticalExistingTrigger(
            TriggerDefinition definition,
            Collection<JsonNode> existingTriggers) {

        for (JsonNode trigger : existingTriggers) {

            String description =
                    trigger.path("description").asText();

            String expression =
                    trigger.path("expression").asText();

            if (definition.description().equals(description)
                    && normalise(definition.expression())
                    .equals(normalise(expression))) {

                return true;
            }
        }

        return false;
    }

    private String normalise(String expression) {
        return expression == null
                ? ""
                : expression.replaceAll("\\s+", "").trim();
    }

    private void createTrigger(TriggerDefinition definition) {

        Map<String, Object> params = new LinkedHashMap<>();

        params.put("description", definition.description());

        params.put("expression", definition.expression());

        params.put("priority", definition.priority());

        // 0 = enabled, 1 = disabled
        params.put("status", definition.enabled() ? 0 : 1);

        params.put("comments", definition.comments());

        // Recovery mode:
        // 0 = use problem expression for recovery
        // 1 = use separate recovery expression
        if (definition.recoveryExpression() != null
                && !definition.recoveryExpression().isBlank()) {

            params.put("recovery_mode", 1);

            params.put(
                    "recovery_expression",
                    definition.recoveryExpression()
            );

        } else {

            params.put("recovery_mode", 0);
        }

        // Unique application ownership tags
        params.put("tags", List.of(
                Map.of(
                        "tag", "managed_by",
                        "value", MANAGED_BY
                ),
                Map.of(
                        "tag", "config_id",
                        "value", definition.configId()
                )
        ));

        JsonNode result =
                zabbixApiClient.call("trigger.create", params);

        JsonNode triggerIds = result.path("triggerids");

        if (!triggerIds.isArray() || triggerIds.isEmpty()) {
            throw new IllegalStateException(
                    "Zabbix did not return a trigger ID for: "
                            + definition.configId()
            );
        }

        log.info(
                "Successfully created trigger: {} (ID: {})",
                definition.description(),
                triggerIds.get(0).asText()
        );
    }
}
