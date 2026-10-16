package com.workflowplatform.core.processinstance.integration.port;

import java.util.Optional;
import java.util.UUID;

/**
 * Cross-module lookup: tra cứu thông tin Process Definition. Sẽ chuyển thành service interface của
 * module processdefinition khi module đó refactor.
 */
public interface ProcessDefinitionLookupPort {

  DefinitionInfo requireActiveByProcessKey(UUID environmentId, String processKey);

  Optional<DefinitionInfo> findByProcessKey(UUID environmentId, String processKey);

  record DefinitionInfo(
      UUID processDefinitionId,
      String processKey,
      String processName,
      int latestVersion,
      boolean active,
      UUID ownerTeamId) {}
}
