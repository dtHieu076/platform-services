package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PublishVersionResponse {
    private ReportDefinitionVersionEntity.VersionStatus status;
    private UUID previousVersionId;
}
