package com.workflowplatform.core.integration.application.query;

public record CheckServiceAvailabilityQuery(
        String environment,
        String serviceId
) {

    public CheckServiceAvailabilityQuery {
        environment = requireText(
                environment,
                "environment"
        );

        serviceId = requireText(
                serviceId,
                "serviceId"
        ).toLowerCase();
    }

    private static String requireText(
            String value,
            String field
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " must not be blank"
            );
        }

        return value.trim();
    }
}