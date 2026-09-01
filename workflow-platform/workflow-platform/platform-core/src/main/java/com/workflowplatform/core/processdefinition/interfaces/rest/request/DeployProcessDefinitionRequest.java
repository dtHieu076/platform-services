package com.workflowplatform.core.processdefinition.interfaces.rest.request;

import java.util.UUID;

/**
 * Request payload dạng JSON đi kèm Multipart File khi gọi API triển khai quy trình.
 */
public record DeployProcessDefinitionRequest(
        String deploySource,
        String migrationPolicy,
        UUID ownerTeamId,
        String changeSummary
) {}