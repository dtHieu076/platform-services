package com.workflowplatform.core.integration.interfaces.rest.response;

import java.util.List;

public record ServicePageResponse(List<ServiceResponse> items, long totalItems, int page, int pageSize) {}
