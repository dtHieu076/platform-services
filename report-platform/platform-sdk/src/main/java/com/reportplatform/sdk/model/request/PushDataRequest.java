package com.reportplatform.sdk.model.request;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDataRequest {
    private String correlationId;
    private String reportCode;
    private JsonNode data;
}
