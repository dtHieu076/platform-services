package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.query.ExportSystemConfigQuery;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigExportResult;

public interface ExportSystemConfigUseCase {
    SystemConfigExportResult execute(ExportSystemConfigQuery query);
}
