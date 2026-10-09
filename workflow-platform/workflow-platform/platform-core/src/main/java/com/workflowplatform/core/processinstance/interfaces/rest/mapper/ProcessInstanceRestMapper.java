package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.query.ListProcessInstancesQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceListItemView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstancePageView;
import com.workflowplatform.core.processinstance.interfaces.rest.request.ListProcessInstancesRequest;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceRestMapper {

  private static final int DEFAULT_PAGE = ListProcessInstancesRequest.DEFAULT_PAGE;
  private static final int DEFAULT_PAGE_SIZE = ListProcessInstancesRequest.DEFAULT_PAGE_SIZE;
  private static final Set<Integer> ALLOWED_PAGE_SIZES = Set.of(10, 20, 50, 100);

  private static final Set<String> ALLOWED_STATUSES =
      Set.of("running", "suspended", "completed", "terminated", "incident");

  private static final Set<String> ALLOWED_SORT_FIELDS =
      Set.of("startTime", "endTime", "status", "processKey", "businessKey");

  private static final Set<String> ALLOWED_SORT_DIRECTIONS = Set.of("asc", "desc");

  private static final int MAX_TEXT_LENGTH = 255;

  public ListProcessInstancesQuery toQuery(
      UUID environmentId, ListProcessInstancesRequest request, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    int page = request.page() == null ? DEFAULT_PAGE : request.page();
    int pageSize = request.pageSize() == null ? DEFAULT_PAGE_SIZE : request.pageSize();

    if (page < 1) {
      throw validationError("page must be greater than or equal to 1");
    }
    if (!ALLOWED_PAGE_SIZES.contains(pageSize)) {
      throw validationError("pageSize must be one of: 10, 20, 50, 100");
    }

    List<String> statuses = normalizeStatuses(request.status());
    String processKey = normalizeWithMaxLength(request.processKey(), "processKey");
    String businessKey = normalizeWithMaxLength(request.businessKey(), "businessKey");

    validateTimeRange(request.startedAfter(), request.startedBefore());

    String sortBy =
        normalizeOrDefault(request.sortBy(), ListProcessInstancesRequest.DEFAULT_SORT_BY);
    if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
      throw validationError(
          "sortBy must be one of: startTime, endTime, status, processKey, businessKey");
    }

    String sortDir =
        normalizeOrDefault(request.sortDir(), ListProcessInstancesRequest.DEFAULT_SORT_DIR)
            .toLowerCase(Locale.ROOT);
    if (!ALLOWED_SORT_DIRECTIONS.contains(sortDir)) {
      throw validationError("sortDir must be asc or desc");
    }

    return new ListProcessInstancesQuery(
        environmentId,
        page,
        pageSize,
        statuses,
        request.processDefinitionId(),
        processKey,
        businessKey,
        request.startedByServiceId(),
        request.startedAfter(),
        request.startedBefore(),
        request.hasIncident(),
        sortBy,
        sortDir,
        actor.teamScopeIds(),
        actor.isPlatformAdmin());
  }

  public PageResponse<ProcessInstanceListItemView> toPageResponse(ProcessInstancePageView view) {
    return PageResponse.of(view.items(), view.page(), view.pageSize(), view.totalItems());
  }

  private List<String> normalizeStatuses(List<String> raw) {
    if (raw == null || raw.isEmpty()) {
      return List.of();
    }
    List<String> normalized = new ArrayList<>(raw.size());
    for (String value : raw) {
      if (value == null || value.isBlank()) {
        continue;
      }
      String candidate = value.trim().toLowerCase(Locale.ROOT);
      if (!ALLOWED_STATUSES.contains(candidate)) {
        throw validationError("status contains unsupported value: " + value);
      }
      if (!normalized.contains(candidate)) {
        normalized.add(candidate);
      }
    }
    return List.copyOf(normalized);
  }

  private String normalizeWithMaxLength(String value, String field) {
    if (value == null || value.isBlank()) {
      return null;
    }
    String normalized = value.trim();
    if (normalized.length() > MAX_TEXT_LENGTH) {
      throw validationError(field + " must not exceed " + MAX_TEXT_LENGTH + " characters");
    }
    return normalized;
  }

  private String normalizeOrDefault(String value, String defaultValue) {
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    return value.trim();
  }

  private void validateTimeRange(Instant after, Instant before) {
    if (after != null && before != null && after.isAfter(before)) {
      throw validationError("startedAfter must be earlier than or equal to startedBefore");
    }
  }

  private BusinessException validationError(String message) {
    return BusinessException.of(ErrorCode.VALIDATION_ERROR, message);
  }
}
