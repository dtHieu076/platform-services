package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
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
public class ReportDefinitionVersionResponse {
    private UUID id;
    private String versionNumber;
    private JsonNode schemaJson;
    private UUID templateId;
    private ReportDefinitionVersionEntity.ChannelDefault channelDefault;
    private ReportDefinitionVersionEntity.TemplateComplexity templateComplexity;
    private Integer subReportCount;
    private UUID providerRegistrationId;
    private String defaultOutputFormat;
    private Integer resultTtlSeconds;
    private ReportDefinitionVersionEntity.VersionStatus status;
    private Instant publishedAt;
    private UUID previousVersionId;
}
