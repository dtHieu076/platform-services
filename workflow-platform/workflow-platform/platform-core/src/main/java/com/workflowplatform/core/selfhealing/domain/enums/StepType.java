package com.workflowplatform.core.selfhealing.domain.enums;

public enum StepType {
    MODEL_TURN, // 1 lượt gọi LLM
    REASONING, // thought LLM trả về
    TOOL_CALL, // agent gọi tool
    TOOL_RESULT, // kết quả tool trả về (đã redact)
    HUMAN_REQUEST, // ask_human
    HUMAN_ANSWER, // người trả lời
    SYSTEM_NOTE, // ghi chú hệ thống (sắp hết budget...)
    FINISH_ATTEMPT, // agent gọi finish
    FINISH_REJECTED, // FinishGate từ chối
    REPORT // báo cáo cuối cùng
}