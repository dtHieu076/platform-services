package com.workflowplatform.core.systemconfig.interfaces.rest.mapper;

import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;
import com.workflowplatform.core.systemconfig.interfaces.rest.response.SystemLogPageResponse;

public final class SystemLogRestMapper {
    public SystemLogPageResponse toResponse(SystemLogPage page) {
        return new SystemLogPageResponse(page.items(), page.totalItems(), page.page(), page.pageSize());
    }
}
