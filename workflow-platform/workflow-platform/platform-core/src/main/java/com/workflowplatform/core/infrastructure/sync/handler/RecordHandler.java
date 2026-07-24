package com.workflowplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Interface cho handler xử lý từng loại record Zeebe.
 *
 * Cách dùng:
 * 1. Implement interface cho từng valueType (PROCESS_INSTANCE, JOB, ...).
 * 2. Đánh dấu bean với @Component.
 * 3. Spring tự inject vào List<RecordHandler> của RecordWorker.
 *
 * Ví dụ:
 *   @Component
 *   public class ProcessInstanceRecordHandler implements RecordHandler {
 *       public String getValueType() { return "PROCESS_INSTANCE"; }
 *       public void handle(JsonNode record, String intent) { ... }
 *   }
 */
public interface RecordHandler {

    /**
     * @return valueType mà handler này xử lý.
     *         VD: "PROCESS_INSTANCE", "JOB", "INCIDENT", "VARIABLE".
     */
    String getValueType();

    /**
     * Xử lý 1 record. Handler chịu trách nhiệm:
     * - Parse record JSON.
     * - UPSERT vào DB với ON CONFLICT WHERE existing.position < EXCLUDED.position.
     * - Emit ApplicationEvent nếu cần.
     *
     * @param record  JSON node của record (đầy đủ metadata + value).
     * @param intent  Intent của record (CREATED, ACTIVATED, COMPLETED, ...).
     */
    void handle(JsonNode record, String intent);
}
