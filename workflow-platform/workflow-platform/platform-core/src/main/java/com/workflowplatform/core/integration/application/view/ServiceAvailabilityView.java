package com.workflowplatform.core.integration.application.view;

public record ServiceAvailabilityView(
        String serviceId,
        boolean available,
        String reason
) {

    public static ServiceAvailabilityView available(
            String serviceId
    ) {
        return new ServiceAvailabilityView(
                serviceId,
                true,
                null
        );
    }

    public static ServiceAvailabilityView alreadyExists(
            String serviceId
    ) {
        return new ServiceAvailabilityView(
                serviceId,
                false,
                "already_exists"
        );
    }
}
