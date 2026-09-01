package com.workflowplatform.core.integration.application.query;

import java.util.UUID;

public record ListServiceCredentialsQuery(String environment, UUID serviceId) {
}
