package com.workflowplatform.core.systemconfig.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SystemConfigContracts {

  private SystemConfigContracts() {}

  // ============================================================
  // ENVIRONMENT
  // ============================================================

  public record CreateEnvironmentRequest(
      @NotBlank(message = "Environment name is required")
          @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
          String name,
      @NotBlank(message = "Display name is required") @Size(max = 255) String displayName,
      String description,
      Boolean isProduction) {}

  public record EnvironmentResponse(
      UUID id,
      String name,
      String displayName,
      String description,
      boolean production,
      Instant createdAt,
      Instant updatedAt) {}

  // ============================================================
  // SYSTEM CONFIG
  // ============================================================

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

  public record ExportSystemConfigRequest(Boolean includeSecrets) {
    public boolean includeSecretsOrDefault() {
      return Boolean.TRUE.equals(includeSecrets);
    }
  }

  public record RestoreSystemConfigRequest(
      Map<String, Object> config, Boolean dryRun, String reason) {
    public RestoreSystemConfigRequest {
      config = config == null ? Map.of() : Map.copyOf(config);
    }
  }

  public record SystemConfigUpdateResponse(
      List<String> updatedKeys,
      ConnectionTestResult connectionTestResult,
      UUID updatedBy,
      Instant updatedAt) {

    public SystemConfigUpdateResponse {
      updatedKeys = updatedKeys == null ? List.of() : List.copyOf(updatedKeys);
    }

    public record ConnectionTestResult(
        boolean required, boolean success, Integer latencyMs, String error) {}
  }

  public record SystemConfigExportResponse(Map<String, Object> config, Instant exportedAt) {
    public SystemConfigExportResponse {
      config = config == null ? Map.of() : Map.copyOf(config);
    }
  }

  public record SystemConfigRestoreResponse(Map<String, Object> values) {
    public SystemConfigRestoreResponse {
      values = values == null ? Map.of() : Map.copyOf(values);
    }
  }

  // ============================================================
  // SYSTEM LOG
  // ============================================================

  public record SystemLogRequest(
      Integer page,
      Integer pageSize,
      String level,
      String module,
      String search,
      Instant from,
      Instant to) {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 20;

    public int safePage() {
      return page == null || page < 1 ? DEFAULT_PAGE : page;
    }

    public int safePageSize() {
      return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
    }
  }

  public record SystemLogPageResponse(
      List<Map<String, Object>> items, int page, int pageSize, long totalItems) {
    public SystemLogPageResponse {
      items = items == null ? List.of() : List.copyOf(items);
    }
  }
}
