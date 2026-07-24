package com.workflowplatform.core.processdefinition.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveProcessDefinitionRequest {

    @NotBlank(message = "Lý do lưu trữ quy trình là bắt buộc")
    @Size(min = 10, max = 500, message = "Lý do lưu trữ quy trình phải từ 10 đến 500 ký tự")
    private String reason;

    private Boolean force;
}