package com.workflowplatform.core.integration.interfaces.rest.mapper;

import com.workflowplatform.core.integration.application.command.GenerateServiceCredentialCommand;
import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.command.UpdateServiceCommand;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceListItemView;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import com.workflowplatform.core.integration.application.view.ServiceView;
import com.workflowplatform.core.integration.interfaces.rest.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.ListServicesRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceResponse;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ServiceRestMapper {

  private static final int DEFAULT_PAGE = 1;
  private static final int DEFAULT_PAGE_SIZE = 20;
  private static final int MAX_PAGE_SIZE = 100;
  private static final int MAX_SEARCH_LENGTH = 120;

  private static final Set<String> ALLOWED_STATUSES = Set.of("inactive", "active", "suspended");

  private static final Set<String> ALLOWED_CONNECTION_STATUSES =
      Set.of("online", "offline", "unknown");

  /* ============================================================
   *  REQUEST → COMMAND / QUERY
   * ============================================================ */

  public RegisterServiceCommand toCommand(
      String environment,
      RegisterServiceRequest request,
      UUID actorId,
      String ipAddress,
      String userAgent) {
    RegisterServiceRequest.TransportConfiguration transport = request.transportConfiguration();

    RegisterServiceRequest.LoadLimits loadLimits = request.loadLimits();

    return new RegisterServiceCommand(
        environment,
        request.serviceId(),
        request.displayName(),
        request.description(),
        request.ownerTeamId(),
        request.communicationMode(),
        transport == null ? null : transport.commandTopic(),
        transport == null ? null : transport.resultTopic(),
        loadLimits == null ? null : loadLimits.maxConcurrentTasks(),
        loadLimits == null ? null : loadLimits.maxTasksPerSecond(),
        actorId,
        ipAddress,
        userAgent);
  }

  public UpdateServiceCommand toCommand(
      String environment, UUID serviceId, UpdateServiceRequest request, UUID actorId) {
    return new UpdateServiceCommand(
        environment,
        serviceId,
        request.displayName(),
        request.description(),
        request.ownerTeamId(),
        request.maxConcurrentTasks(),
        request.maxTasksPerSecond(),
        actorId);
  }

  public GenerateServiceCredentialCommand toCommand(
      String environment, UUID serviceId, GenerateServiceCredentialRequest request, UUID actorId) {
    return new GenerateServiceCredentialCommand(
        environment,
        serviceId,
        request.label(),
        request.expiresInDays(),
        Boolean.TRUE.equals(request.revokeExisting()),
        actorId);
  }

  public ListServicesQuery toQuery(UUID environmentId, ListServicesRequest request) {
    ListServicesRequest safeRequest =
        request == null ? new ListServicesRequest(null, null, null, null, null, null) : request;

    int page = safeRequest.page() == null ? DEFAULT_PAGE : safeRequest.page();

    int pageSize = safeRequest.pageSize() == null ? DEFAULT_PAGE_SIZE : safeRequest.pageSize();

    if (page < 1) {
      throw validationError("page must be greater than or equal to 1");
    }

    if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
      throw validationError("pageSize must be between 1 and " + MAX_PAGE_SIZE);
    }

    String search = normalize(safeRequest.search());

    if (search != null && search.length() > MAX_SEARCH_LENGTH) {
      throw validationError("search must not exceed " + MAX_SEARCH_LENGTH + " characters");
    }

    String status = normalizeLowerCase(safeRequest.status());

    if (status != null && !ALLOWED_STATUSES.contains(status)) {
      throw validationError("status must be one of: " + "inactive, active, suspended");
    }

    String connectionStatus = normalizeLowerCase(safeRequest.connectionStatus());

    if (connectionStatus != null && !ALLOWED_CONNECTION_STATUSES.contains(connectionStatus)) {
      throw validationError("connectionStatus must be one of: " + "online, offline, unknown");
    }

    return new ListServicesQuery(
        environmentId, page, pageSize, search, safeRequest.ownerTeamId(), status, connectionStatus);
  }

  /* ============================================================
   *  VIEW → RESPONSE
   *
   *  Chỉ còn duy nhất ServiceView → ServiceResponse giữ lại
   *  (outlier: transportConfiguration + loadLimits lồng nhau).
   * ============================================================ */

  public ServiceResponse toResponse(ServiceView view) {
    if (view == null) {
      return null;
    }

    ServiceResponse.TransportConfiguration transportConfiguration =
        "kafka".equalsIgnoreCase(view.communicationMode())
            ? new ServiceResponse.TransportConfiguration(
                view.kafkaCommandTopic(), view.kafkaResultTopic())
            : null;

    ServiceResponse.LoadLimits loadLimits =
        new ServiceResponse.LoadLimits(view.maxConcurrentTasks(), view.maxTasksPerSecond());

    return new ServiceResponse(
        view.id(),
        view.name(),
        view.displayName(),
        view.description(),
        view.ownerTeamId(),
        view.communicationMode(),
        transportConfiguration,
        loadLimits,
        view.status(),
        view.connectionStatus(),
        view.createdAt(),
        view.updatedAt());
  }

  /* ============================================================
   *  PAGE — trả thẳng View
   * ============================================================ */

  public PageResponse<ServiceListItemView> toPageResponse(ServicePageView view) {
    if (view == null) {
      throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Service page result must not be null");
    }

    return PageResponse.of(view.items(), view.page(), view.pageSize(), view.totalItems());
  }

  /* ============================================================
   *  HELPERS
   * ============================================================ */

  private String normalize(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private String normalizeLowerCase(String value) {
    String normalized = normalize(value);

    return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
  }

  private BusinessException validationError(String message) {
    return BusinessException.of(ErrorCode.VALIDATION_ERROR, message);
  }
}
