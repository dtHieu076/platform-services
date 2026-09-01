package com.workflowplatform.core.integration.application.query;

import java.util.UUID;

public record GetServiceByIdQuery(String environment, UUID serviceId) {
}
