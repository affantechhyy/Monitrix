
package com.monitoring.backend.dto;

public record TriggerDTO(
        String triggerId,
        String description,
        String expression,
        String status,
        String statusLabel,
        String value,
        String problemStatus,
        String state,
        String stateLabel,
        String priority,
        String severity,
        String lastChange,
        String comments,
        String error,
        String recoveryExpression
) {
}
