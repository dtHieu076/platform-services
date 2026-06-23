package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionEntity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReportDefinitionResponse {
    private UUID id;
    private UUID tenantId;
    private String tenantCode;
    private String reportCode;
    private ReportDefinitionEntity.ReportDefinitionStatus status;
    private ReportDefinitionVersionResponse firstVersion;
    private Instant createdAt;
}
