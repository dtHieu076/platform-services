package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeIntent;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebePartitionId;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeRecordKey;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeRecordPosition;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeRecordType;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeValueType;
import java.time.Instant;

public final class ZeebeExportedRecordMapper {
    public ZeebeExportedRecord toDomain(JsonNode record) {
        return new ZeebeExportedRecord(
            new ZeebeRecordKey(nullableLong(record.path("key"))),
            new ZeebeRecordPosition(nullableLong(record.path("position"))),
            new ZeebePartitionId(nullableInt(record.path("partitionId"))),
            new ZeebeRecordType(record.path("recordType").asText("")),
            new ZeebeValueType(record.path("valueType").asText("")),
            new ZeebeIntent(record.path("intent").asText("")),
            timestamp(record),
            record,
            record.path("value"));
    }

    private Long nullableLong(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asLong();
    }

    private Integer nullableInt(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asInt();
    }

    private Instant timestamp(JsonNode record) {
        JsonNode timestampNode = record.path("timestamp");
        if (timestampNode.isMissingNode() || timestampNode.isNull() || timestampNode.asText().isBlank()) {
            return null;
        }
        try {
            return Instant.parse(timestampNode.asText());
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
