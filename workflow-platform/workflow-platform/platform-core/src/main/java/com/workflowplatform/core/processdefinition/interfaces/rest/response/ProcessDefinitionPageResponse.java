package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.util.List;

/**
 * REST Response DTO phân trang danh sách quy trình.
 */
public record ProcessDefinitionPageResponse(
        List<ProcessDefinitionResponse> items,
        long totalItems,
        int page,
        int pageSize
) {}