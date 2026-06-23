package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.core.job.dto.DeliveryPreference;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReportDefinitionRequest {

    @NotNull(message = "tenantId is required")
    private UUID tenantId;

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    @NotNull(message = "templateId is required")
    private UUID templateId;

    @NotNull(message = "schema is required")
    private JsonNode schema;

    private ReportDefinitionVersionEntity.ChannelDefault channelDefault;

    @Builder.Default
    private ReportDefinitionVersionEntity.TemplateComplexity templateComplexity = ReportDefinitionVersionEntity.TemplateComplexity.MEDIUM;

    @Builder.Default
    private Integer subReportCount = 0;

    private UUID providerRegistrationId;

    @Builder.Default
    private String defaultOutputFormat = "PDF";

    private Integer resultTtlSeconds;

    private DeliveryPreference deliveryPreference;
}
