package com.workflowplatform.core.integration.interfaces.rest.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record RegisterServiceRequest(
    @NotBlank(message = "Service ID không được để trống")
        @Pattern(
            regexp = "^[a-z0-9_-]{3,64}$",
            message =
                "Service ID phải có từ 3 đến 64 ký tự và chỉ chứa chữ thường, số, dấu gạch dưới"
                    + " hoặc gạch ngang")
        String serviceId,
    @NotBlank(message = "Tên hiển thị Service không được để trống")
        @Size(min = 2, max = 120, message = "Tên hiển thị Service phải có từ 2 đến 120 ký tự")
        String displayName,
    @NotBlank(message = "Mô tả Service không được để trống")
        @Size(max = 500, message = "Mô tả Service không được vượt quá 500 ký tự")
        String description,
    @NotNull(message = "Owner Team là bắt buộc") UUID ownerTeamId,
    @NotBlank(message = "Kênh giao tiếp là bắt buộc")
        @Pattern(
            regexp = "^(rest_polling|kafka)$",
            message = "Kênh giao tiếp phải là rest_polling hoặc kafka")
        String communicationMode,
    @Valid TransportConfiguration transportConfiguration,
    @NotNull(message = "Giới hạn tải là bắt buộc") @Valid LoadLimits loadLimits) {

  public record TransportConfiguration(
      @Size(max = 255, message = "Kafka command topic không được vượt quá 255 ký tự")
          String commandTopic,
      @Size(max = 255, message = "Kafka result topic không được vượt quá 255 ký tự")
          String resultTopic) {}

  public record LoadLimits(
      @NotNull(message = "maxConcurrentTasks là bắt buộc")
          @Min(value = 1, message = "maxConcurrentTasks phải lớn hơn 0")
          Integer maxConcurrentTasks,
      @NotNull(message = "maxTasksPerSecond là bắt buộc")
          @DecimalMin(
              value = "0.0",
              inclusive = false,
              message = "maxTasksPerSecond phải lớn hơn 0")
          BigDecimal maxTasksPerSecond) {}
}
