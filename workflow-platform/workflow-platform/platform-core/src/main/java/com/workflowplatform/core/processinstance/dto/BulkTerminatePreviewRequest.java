package com.workflowplatform.core.processinstance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkTerminatePreviewRequest {
    // Tái sử dụng đối tượng Filter đã được tối ưu hóa sẵn trong hệ thống
    private com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest.Filter filter;
}