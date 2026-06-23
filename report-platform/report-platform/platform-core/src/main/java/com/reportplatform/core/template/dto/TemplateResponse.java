package com.reportplatform.core.template.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TemplateResponse {
    private UUID id;
    private UUID tenantId;
    private String tenantCode;
    private String fileStorageKey;
    private String jrxmlChecksum;
    private List<String> outputFormatsSupported;
    private Instant createdAt;
}
