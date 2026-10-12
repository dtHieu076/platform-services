package com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;

public record ProcessZeebeExportedRecordRequest(ZeebeExportedRecord record) {}
