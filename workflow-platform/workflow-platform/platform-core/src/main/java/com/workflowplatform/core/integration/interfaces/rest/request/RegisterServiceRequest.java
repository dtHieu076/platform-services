package com.workflowplatform.core.integration.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record RegisterServiceRequest(
        @NotBlank(message = "Service ID không được để trống")
        @Pattern(regexp = "^[a-z0-9_-]{1,64}$", message = "Service ID phải có độ dài từ 1 đến 64 ký tự và chỉ chứa chữ thường, số, dấu gạch nối hoặc gạch dưới")
        String name,

        @NotBlank(message = "Tên hiển thị Service không được để trống")
        @Size(min = 2, max = 120, message = "Tên hiển thị Service phải từ 2 đến 120 ký tự")
        String displayName,

        @Size(max = 2000, message = "Mô tả Service không được vượt quá 2000 ký tự")
        String description,

        @NotNull(message = "Đội ngũ sở hữu quản lý (Owner Team) là bắt buộc")
        UUID ownerTeamId,

        @NotBlank(message = "Kênh giao tiếp là bắt buộc (REST_POLLING hoặc KAFKA)")
        String communicationMode,

        String kafkaCommandTopic,

        String kafkaResultTopic,

        Integer maxConcurrentTasks,

        BigDecimal maxTasksPerSecond
) {}
