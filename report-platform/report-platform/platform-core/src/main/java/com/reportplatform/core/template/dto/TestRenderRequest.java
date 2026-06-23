package com.reportplatform.core.template.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestRenderRequest {

    @NotNull(message = "sampleData is required")
    private JsonNode sampleData;

    private String outputFormat;
}
