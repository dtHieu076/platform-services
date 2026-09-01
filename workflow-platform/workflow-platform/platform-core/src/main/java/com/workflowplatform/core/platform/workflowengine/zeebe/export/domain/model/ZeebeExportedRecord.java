package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeIntent;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebePartitionId;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeRecordKey;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeRecordPosition;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeRecordType;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeValueType;
import java.time.Instant;

public record ZeebeExportedRecord(
    ZeebeRecordKey key,
    ZeebeRecordPosition position,
    ZeebePartitionId partitionId,
    ZeebeRecordType recordType,
    ZeebeValueType valueType,
    ZeebeIntent intent,
    Instant timestamp,
    JsonNode rawRecord,
    JsonNode value) {
}
