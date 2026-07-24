package com.workflowplatform.core.processdefinition.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnarchiveProcessDefinitionRequest {

    @NotBlank(message = "Bắt buộc gõ lại chính xác bpmn_process_id")
    private String bpmnProcessId;

    @NotBlank(message = "Lý do khôi phục quy trình là bắt buộc")
    private String reason;

    @NotNull(message = "Xác nhận confirm: true là bắt buộc")
    private Boolean confirm;
}