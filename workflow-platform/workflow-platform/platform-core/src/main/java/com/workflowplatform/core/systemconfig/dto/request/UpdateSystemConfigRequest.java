package com.workflowplatform.core.systemconfig.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateSystemConfigRequest(
    @NotBlank(message = "Config group is required") String group,
    @NotEmpty(message = "At least one config is required") @Valid List<Item> configs,
    String reason,
    Boolean testConnectionBeforeSave) {

  public UpdateSystemConfigRequest {
    configs = configs == null ? List.of() : List.copyOf(configs);
  }

  public record Item(
      @NotBlank(message = "Key is required") String key,
      @NotNull(message = "Value is required") String value) {}
}
