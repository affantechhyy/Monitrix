
package com.monitoring.backend.triggers.model;

public record TriggerDefinition(
        String configId,
        String hostTechnicalName,
        String description,
        String expression,
        String recoveryExpression,
        int priority,
        boolean enabled,
        String comments
) {
}
