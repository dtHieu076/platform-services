package com.workflowplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Dispatcher cho valueType = PROCESS_INSTANCE.
 *
 * Zeebe gộp cả root instance và element vào cùng valueType PROCESS_INSTANCE.
 * Phân biệt qua field value.bpmnElementType:
 *  - "PROCESS" → ProcessInstanceRecordHandler (xử lý bảng process_instances)
 *  - Còn lại   → ElementRecordHandler (xử lý bảng process_instance_elements)
 *
 * Đây là handler DUY NHẤT được đăng ký cho PROCESS_INSTANCE.
 * ProcessInstanceRecordHandler và ElementRecordHandler KHÔNG implement RecordHandler
 * để tránh xung đột trong RecordWorker handlerMap.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessInstanceValueTypeDispatcher implements RecordHandler {

    private final ProcessInstanceRecordHandler processHandler;
    private final ElementRecordHandler elementHandler;

    @Override
    public String getValueType() {
        return "PROCESS_INSTANCE";
    }

    @Override
    public void handle(JsonNode record, String intent) {
        String bpmnElementType = record.path("value").path("bpmnElementType").asText();

        if ("PROCESS".equals(bpmnElementType)) {
            processHandler.handle(record, intent);
        } else {
            elementHandler.handle(record, intent);
        }
    }
}
