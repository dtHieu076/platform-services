package com.reportplatform.core.provider.dto;

import com.fasterxml.jackson.databind.JsonNode;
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
public class PushDataRequest {

    @NotBlank(message = "correlationId is required")
    private String correlationId;

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    @NotNull(message = "data is required")
    private JsonNode data;
}
