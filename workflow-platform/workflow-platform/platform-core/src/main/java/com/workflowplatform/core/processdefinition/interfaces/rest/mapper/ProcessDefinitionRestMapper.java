package com.workflowplatform.core.processdefinition.interfaces.rest.mapper;

import com.workflowplatform.core.processdefinition.application.command.*;
import com.workflowplatform.core.processdefinition.application.view.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.*;

import java.util.UUID;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionPageView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionView;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.ListProcessDefinitionsRequest;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ProcessDefinitionResponse;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class ProcessDefinitionRestMapper {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "active",
            "suspended",
            "archived"
    );

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "name",
            "status",
            "latestVersion",
            "createdAt",
            "updatedAt"
    );

    private static final Set<String> ALLOWED_SORT_DIRECTIONS = Set.of(
            "asc",
            "desc"
    );

    public DeployProcessDefinitionCommand toCommand(
            UUID environmentId,
            String bpmnContent,
            String fileName,
            DeployProcessDefinitionRequest request,
            UUID actorId
    ) {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                request,
                "request is required"
        );

        Objects.requireNonNull(
                actorId,
                "actorId is required"
        );

        List<TopicServiceAssignment> assignments =
            request.topicAssignments()
                    .stream()
                    .map(item ->
                            new TopicServiceAssignment(
                                    item.topicName(),
                                    item.primaryServiceId()
                            )
                    )
                    .toList();

        return new DeployProcessDefinitionCommand(
                environmentId,
                bpmnContent,
                fileName,
            request.name(),
            request.deploySource(),
            request.migrationPolicy(),
            request.ownerTeamId(),
            actorId,
                request.changeSummary(),
                assignments
        );
    }

    public ValidateBpmnCommand toCommand(ValidateBpmnRequest r, UUID actorId) {
        return new ValidateBpmnCommand(r.bpmnContent(), r.fileName(), actorId);
    }

    public SuspendProcessDefinitionCommand toCommand(UUID id, SuspendProcessDefinitionRequest r, UUID actorId) {
        return new SuspendProcessDefinitionCommand(id, r.suspendRunningInstances(), r.reason(), actorId);
    }

    public ActivateProcessDefinitionCommand toCommand(UUID id, ActivateProcessDefinitionRequest r, UUID actorId) {
        return new ActivateProcessDefinitionCommand(id, r.reason(), actorId);
    }

    public ArchiveProcessDefinitionCommand toCommand(UUID id, ArchiveProcessDefinitionRequest r, UUID actorId) {
        return new ArchiveProcessDefinitionCommand(id, r.force(), r.reason(), actorId);
    }

    public UnarchiveProcessDefinitionCommand toCommand(UUID id, UnarchiveProcessDefinitionRequest r, UUID actorId) {
        return new UnarchiveProcessDefinitionCommand(id, r.reason(), actorId);
    }

    public ChangeProcessOwnerCommand toCommand(UUID id, ChangeOwnerRequest r, UUID actorId) {
        return new ChangeProcessOwnerCommand(id, r.ownerTeamId(), actorId);
    }

    public UpdateProcessMetadataCommand toCommand(UUID id, UpdateMetadataRequest r, UUID actorId) {
        return new UpdateProcessMetadataCommand(id, r.description(), r.tags(), actorId);
    }

    public MigrateProcessDefinitionCommand toCommand(UUID id, MigrateProcessDefinitionRequest r, UUID actorId) {
        return new MigrateProcessDefinitionCommand(id, r.targetVersion(), r.confirmed(), r.reason(), actorId);
    }

    public ValidateBpmnResponse toResponse(
        ValidateBpmnView view
) {
    List<BpmnServiceTaskResponse> serviceTasks =
            view.serviceTasks()
                    .stream()
                    .map(task ->
                            new BpmnServiceTaskResponse(
                                    task.elementId(),
                                    task.elementName(),
                                    task.topicName()
                            )
                    )
                    .toList();

    return new ValidateBpmnResponse(
            view.valid(),
            view.bpmnProcessId(),
            view.errors(),
            view.warnings(),
            serviceTasks
    );
}

    public ProcessDefinitionVersionResponse toResponse(ProcessDefinitionVersionView v) {
        return new ProcessDefinitionVersionResponse(
                v.versionNumber(),
                v.zeebeDeploymentKey(),
                v.zeebeProcessDefinitionKey(),
                v.deploySource(),
                v.deployedBy(),
                v.deployedByName(),
                v.deployedAt(),
                v.changeSummary(),
                v.bpmnContent());
    }

    public ProcessDefinitionDetailResponse toResponse(ProcessDefinitionDetailView v) {
        return new ProcessDefinitionDetailResponse(
                v.id(),
                v.bpmnProcessId(),
                v.name(),
                v.description(),
                v.status(),
                v.latestVersion(),
                v.ownerTeamId(),
                v.ownerTeamName(),
                v.tags(),
                v.versions().stream().map(this::toResponse).toList(),
                v.runningInstanceCount(),
                v.openIncidentCount(),
                v.createdAt(),
                v.updatedAt());
    }

    public PageResponse<ProcessDefinitionResponse> toPageResponse(
            ProcessDefinitionPageView view
    ) {
        Objects.requireNonNull(view, "view is required");

        return PageResponse.of(
                view.items()
                        .stream()
                        .map(this::toResponse)
                        .toList(),
                view.page(),
                view.pageSize(),
                view.totalItems()
        );
    }

    public ProcessDefinitionLookupResponse toResponse(ProcessDefinitionLookupView v) {
        return new ProcessDefinitionLookupResponse(
                v.processDefinitionId(),
                v.processKey(),
                v.processName(),
                v.latestVersion(),
                v.ownerTeamName());
    }

    public ListProcessDefinitionsQuery toQuery(
            UUID environmentId,
            ListProcessDefinitionsRequest request,
            ActorPrincipal actor
    ) {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                request,
                "request is required"
        );

        Objects.requireNonNull(
                actor,
                "actor is required"
        );

        int page = request.page() == null
                ? DEFAULT_PAGE
                : request.page();

        int pageSize = request.pageSize() == null
                ? DEFAULT_PAGE_SIZE
                : request.pageSize();

        if (page < 1) {
            throw validationError(
                    "page must be greater than or equal to 1"
            );
        }

        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw validationError(
                    "pageSize must be between 1 and "
                    + MAX_PAGE_SIZE
            );
        }

        String search = normalizeNullable(
                request.search()
        );

        String status = normalizeLowerCase(
                request.status()
        );

        if (status != null
                && !ALLOWED_STATUSES.contains(status)) {
            throw validationError(
                    "status must be one of: "
                    + "active, suspended, archived"
            );
        }

        String sortBy = normalizeOrDefault(
                request.sortBy(),
                "createdAt"
        );

        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw validationError(
                    "sortBy must be one of: "
                    + "name, status, latestVersion, "
                    + "createdAt, updatedAt"
            );
        }

        String sortDir = normalizeOrDefault(
                request.sortDir(),
                "desc"
        ).toLowerCase(Locale.ROOT);

        if (!ALLOWED_SORT_DIRECTIONS.contains(sortDir)) {
            throw validationError(
                    "sortDir must be asc or desc"
            );
        }

        return new ListProcessDefinitionsQuery(
                environmentId,
                page,
                pageSize,
                search,
                request.ownerTeamId(),
                status,
                normalizeTags(request.tags()),
                sortBy,
                sortDir,
                actor.teamScopeIds(),
                actor.isPlatformAdmin()
        );
    }

    public ProcessDefinitionResponse toResponse(
            ProcessDefinitionView view
    ) {
        Objects.requireNonNull(view, "view is required");

        return new ProcessDefinitionResponse(
                view.id(),
                view.bpmnProcessId(),
                view.name(),
                view.description(),
                view.status(),
                view.latestVersion(),
                view.ownerTeamId(),
                view.ownerTeamName(),
                view.tags() == null
                ? List.of()
                : List.copyOf(view.tags()),
                view.runningInstanceCount(),
                view.openIncidentCount(),
                view.createdAt(),
                view.updatedAt()
        );
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private String normalizeOrDefault(
            String value,
            String defaultValue
    ) {
        String normalized = normalizeNullable(value);
        return normalized == null
                ? defaultValue
                : normalized;
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        return tags.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .map(tag -> tag.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
    }

    private String normalizeLowerCase(String value) {
        String normalized = normalizeNullable(value);

        return normalized == null
                ? null
                : normalized.toLowerCase(Locale.ROOT);
    }

    private BusinessException validationError(
            String message
    ) {
        return BusinessException.of(
                ErrorCode.VALIDATION_ERROR,
                message
        );
    }
}