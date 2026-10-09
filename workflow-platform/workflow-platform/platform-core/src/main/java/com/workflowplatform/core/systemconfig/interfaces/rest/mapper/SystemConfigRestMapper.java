package com.workflowplatform.core.systemconfig.interfaces.rest.mapper;

import com.workflowplatform.core.systemconfig.application.command.RestoreSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.command.UpdateSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.query.ExportSystemConfigQuery;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigRestoreResult;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigValue;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.ExportConfigRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.RestoreConfigRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.UpdateSystemConfigRequest;

public final class SystemConfigRestMapper {
  public UpdateSystemConfigCommand toCommand(
      String environment, UpdateSystemConfigRequest request) {
    return new UpdateSystemConfigCommand(
        environment,
        new ConfigGroup(request.group()),
        request.configs().stream()
            .map(
                item ->
                    new UpdateSystemConfigCommand.Item(
                        new ConfigKey(item.key()), new ConfigValue(item.value())))
            .toList(),
        request.reason(),
        request.testConnectionBeforeSave());
  }

  public RestoreSystemConfigCommand toCommand(String environment, RestoreConfigRequest request) {
    return new RestoreSystemConfigCommand(
        environment, request.config(), request.dryRun(), request.reason());
  }

  public ExportSystemConfigQuery toQuery(String environment, ExportConfigRequest request) {
    return new ExportSystemConfigQuery(
        environment, request == null ? null : request.includeSecrets());
  }

  public SystemConfigRestoreResult toResult(SystemConfigRestoreResult result) {
    return result;
  }
}
