package com.workflowplatform.core.integration.dto.response;

import java.util.UUID;

/**
 * Reference 1 service task (element trong BPMN) đang trỏ tới 1 topic.
 *
 * <p>Dùng cho grouped view: service tham gia process nào, tại element nào, dùng topic nào.
 */
public record ServiceProcessReferenceResponse(
    UUID processDefinitionId,
    String processKey,
    String processName,
    String processStatus,
    UUID ownerTeamId,
    String ownerTeamName,
    int latestVersion,
    UUID topicId,
    String topicName,
    String elementId,
    String elementName) {}
