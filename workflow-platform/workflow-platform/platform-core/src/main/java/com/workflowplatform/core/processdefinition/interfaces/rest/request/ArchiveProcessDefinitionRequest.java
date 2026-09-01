package com.workflowplatform.core.processdefinition.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * REST Request DTO: Yêu cầu lưu trữ quy trình (hỗ trợ Force Archive).
 */
public record ArchiveProcessDefinitionRequest(
        boolean force,
        @NotBlank(message = "reason is required") @Size(min = 10, max = 2000, message = "reason must be at least 10 characters") String reason) {
}