package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.usecase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.IngestZeebeRecordBatchCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.mapper.ZeebeExportedRecordMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.IngestZeebeRecordBatchUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportSignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.view.ZeebeIngestReceiptView;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportSignaturePolicy;
import java.util.ArrayList;
import java.util.List;

public final class IngestZeebeRecordBatchHandler implements IngestZeebeRecordBatchUseCase {
    private final ObjectMapper objectMapper;
    private final ZeebeExportSignaturePort signaturePort;
    private final ZeebeExportSignaturePolicy signaturePolicy;
    private final ZeebeExportedRecordMapper mapper;
    private final ZeebeExportQueuePort queue;

    public IngestZeebeRecordBatchHandler(ObjectMapper objectMapper, ZeebeExportSignaturePort signaturePort,
        ZeebeExportSignaturePolicy signaturePolicy, ZeebeExportedRecordMapper mapper, ZeebeExportQueuePort queue) {
        this.objectMapper = objectMapper;
        this.signaturePort = signaturePort;
        this.signaturePolicy = signaturePolicy;
        this.mapper = mapper;
        this.queue = queue;
    }

    @Override
    public ZeebeIngestReceiptView execute(IngestZeebeRecordBatchCommand command) {
        signaturePolicy.requireValid(signaturePort.verify(command.payload(), command.signature()));
        List<JsonNode> records = parseRecords(command.payload());
        int queued = 0;
        for (JsonNode record : records) {
            try {
                queue.put(mapper.toDomain(record));
                queued++;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("ZEEBE_EXPORT_QUEUE_INTERRUPTED", ex);
            }
        }
        return new ZeebeIngestReceiptView(records.size(), queued);
    }

    private List<JsonNode> parseRecords(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode recordsNode = root.isArray() ? root : root.path("records");
            List<JsonNode> records = new ArrayList<>();
            if (recordsNode.isArray()) {
                recordsNode.forEach(records::add);
            }
            return records;
        } catch (Exception ex) {
            throw new IllegalArgumentException("ZEEBE_EXPORT_PAYLOAD_INVALID", ex);
        }
    }
}
