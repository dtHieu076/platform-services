package com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response;

/**
 * @param acceptedCount số record nhận từ Zeebe (sau verify signature)
 * @param queuedCount   số record thực sự vào queue (sau filter valueType)
 */
public record ZeebeIngestReceiptResponse(int acceptedCount, int queuedCount) {}
