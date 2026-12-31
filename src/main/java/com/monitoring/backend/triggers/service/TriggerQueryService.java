package com.monitoring.backend.triggers.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.monitoring.backend.dto.TriggerDTO;
import com.monitoring.backend.zabbix.client.ZabbixApiClient;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TriggerQueryService {
    private final ZabbixApiClient zabbixApiClient;

    public TriggerQueryService(ZabbixApiClient zabbixApiClient) {
        this.zabbixApiClient = zabbixApiClient;
    }

    public List<TriggerDTO> getTriggersByHostId(String hostId) {

        // Step 1: Verify that the host exists.
        Map<String, Object> hostParams = new LinkedHashMap<>();

        hostParams.put("hostids", List.of(hostId));
        hostParams.put("output", List.of("hostid"));

        JsonNode hostResult =
                zabbixApiClient.call("host.get", hostParams);

        if (!hostResult.isArray() || hostResult.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Host not found in Zabbix: " + hostId
            );
        }

        // Step 2: Prepare trigger.get parameters.
        Map<String, Object> params = new LinkedHashMap<>();

        params.put("hostids", List.of(hostId));

        params.put("output", List.of(
                "triggerid",
                "description",
                "expression",
                "status",
                "value",
                "state",
                "priority",
                "lastchange",
                "comments",
                "error",
                "recovery_expression"
        ));

        // Expand functions and macros in expressions.
        params.put("expandExpression", true);

        // Sort triggers by severity, highest first.
        params.put("sortfield", "priority");
        params.put("sortorder", "DESC");

        // Step 3: Call Zabbix API.
        JsonNode result =
                zabbixApiClient.call("trigger.get", params);

        if (!result.isArray()) {
            throw new IllegalStateException(
                    "Invalid response received from Zabbix trigger.get"
            );
        }

        // Step 4: Convert Zabbix JSON into our DTOs.
        List<TriggerDTO> triggers = new ArrayList<>();

        for (JsonNode trigger : result) {

            String status =
                    trigger.path("status").asText();

            String value =
                    trigger.path("value").asText();

            String state =
                    trigger.path("state").asText();

            String priority =
                    trigger.path("priority").asText();

            triggers.add(new TriggerDTO(

                    trigger.path("triggerid").asText(),

                    trigger.path("description").asText(),

                    trigger.path("expression").asText(),

                    status,
                    getStatusLabel(status),

                    value,
                    getProblemStatus(value),

                    state,
                    getStateLabel(state),

                    priority,
                    getSeverityLabel(priority),

                    trigger.path("lastchange").asText(),

                    trigger.path("comments").asText(),

                    trigger.path("error").asText(),

                    trigger.path("recovery_expression").asText()
            ));
        }

        return List.copyOf(triggers);
    }

    private String getStatusLabel(String status) {

        return switch (status) {
            case "0" -> "ENABLED";
            case "1" -> "DISABLED";
            default -> "UNKNOWN";
        };
    }

    private String getProblemStatus(String value) {

        return switch (value) {
            case "0" -> "OK";
            case "1" -> "PROBLEM";
            default -> "UNKNOWN";
        };
    }

    private String getStateLabel(String state) {

        return switch (state) {
            case "0" -> "NORMAL";
            case "1" -> "UNKNOWN";
            default -> "UNKNOWN";
        };
    }

    private String getSeverityLabel(String priority) {

        return switch (priority) {
            case "0" -> "NOT_CLASSIFIED";
            case "1" -> "INFORMATION";
            case "2" -> "WARNING";
            case "3" -> "AVERAGE";
            case "4" -> "HIGH";
            case "5" -> "DISASTER";
            default -> "UNKNOWN";
        };
    }
}
