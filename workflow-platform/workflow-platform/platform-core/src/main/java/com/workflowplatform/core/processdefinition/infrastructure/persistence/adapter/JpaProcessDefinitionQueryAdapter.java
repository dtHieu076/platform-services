package com.workflowplatform.core.processdefinition.infrastructure.persistence.adapter;

import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.query.*;
import com.workflowplatform.core.processdefinition.application.view.*;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.specification.ProcessDefinitionJpaSpecification;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapter triển khai ProcessDefinitionQueryPort:
 * Xử lý truy vấn chi tiết, bảo vệ phạm vi Scoped RBAC,
 * lấy counters từ Shadow DB và tải BPMN XML.
 */
public final class JpaProcessDefinitionQueryAdapter implements ProcessDefinitionQueryPort {

    private final ProcessDefinitionSpringDataRepository definitions;
    private final ProcessDefinitionVersionRepositoryPort versions;
    private final ProcessTagRepositoryPort tags;
    private final ProcessInstanceCounterPort counters;
    private final TeamLookupPort teams;

    public JpaProcessDefinitionQueryAdapter(
            ProcessDefinitionSpringDataRepository definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            TeamLookupPort teams) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.versions = Objects.requireNonNull(versions, "versions");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.counters = Objects.requireNonNull(counters, "counters");
        this.teams = Objects.requireNonNull(teams, "teams");
    }

    @Override
    public ProcessDefinitionPageView list(ListProcessDefinitionsQuery query) {
        Pageable pageable = PageRequest.of(query.page() - 1, query.pageSize());
        var spec = ProcessDefinitionJpaSpecification.fromQuery(query);

        var page = definitions.findAll(spec, pageable);

        List<ProcessDefinitionView> items = page.stream().map(e -> {
            UUID defId = e.getId();
            UUID teamId = e.getOwnerTeamId();
            String teamName = teamId != null ? teams.displayName(teamId) : null;
            List<String> processTags = tags.findTagNames(defId);
            int runningCount = (int) counters.countRunningByDefinitionId(defId);
            int incidentCount = (int) counters.countOpenIncidentsByDefinitionId(defId);

            return new ProcessDefinitionView(
                    e.getId(),
                    e.getBpmnProcessId(),
                    e.getName(),
                    e.getDescription(),
                    e.getStatus(),
                    e.getLatestVersion(),
                    teamId,
                    teamName,
                    processTags,
                    runningCount,
                    incidentCount,
                    e.getCreatedAt(),
                    e.getUpdatedAt());
        }).toList();

        return new ProcessDefinitionPageView(items, page.getTotalElements(), query.page(), query.pageSize());
    }

    @Override
    public ProcessDefinitionDetailView detail(GetProcessDefinitionByIdQuery query) {
        var entity = definitions.findByIdAndEnvironmentId(query.processDefinitionId(), query.environmentId())
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: "
                                + query.processDefinitionId()));

        // Kiểm tra quyền hạn Scoped RBAC đối với Process Owner / Operator
        if (!query.isPlatformAdmin() && entity.getOwnerTeamId() != null) {
            if (!query.scopeTeamIds().contains(entity.getOwnerTeamId())) {
                throw BusinessException.of(
                        ErrorCode.ACCESS_DENIED,
                        "Access denied: You do not have permission to view process definition of this team.");
            }
        }

        UUID defId = entity.getId();
        UUID teamId = entity.getOwnerTeamId();
        String teamName = teamId != null ? teams.displayName(teamId) : null;
        List<String> processTags = tags.findTagNames(defId);
        int runningCount = (int) counters.countRunningByDefinitionId(defId);
        int incidentCount = (int) counters.countOpenIncidentsByDefinitionId(defId);

        // Lấy danh sách lịch sử phiên bản (sắp xếp giảm dần theo version number)
        var versionViews = versions.findByDefinitionId(defId).stream()
                .map(v -> new ProcessDefinitionVersionView(
                        v.versionNumber().value(),
                        v.zeebeDeploymentKey().value(),
                        v.zeebeProcessDefinitionKey().value(),
                        v.deploySource().name().toLowerCase(),
                        v.deployedBy(),
                        null,
                        v.deployedAt(),
                        v.changeSummary() == null ? null : v.changeSummary().value(),
                        v.bpmnContent().value()))
                .toList();

        return new ProcessDefinitionDetailView(
                entity.getId(),
                entity.getBpmnProcessId(),
                entity.getName(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getLatestVersion(),
                teamId,
                teamName,
                processTags,
                versionViews,
                runningCount,
                incidentCount,
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    @Override
    public ProcessDefinitionVersionView version(GetProcessDefinitionVersionQuery query) {
        var v = versions.findByDefinitionIdAndVersion(query.processDefinitionId(), query.versionNumber())
                .orElseThrow(() -> BusinessException.of(
                        ErrorCode.VERSION_NOT_FOUND,
                        "Version " + query.versionNumber()
                                + " not found for process definition ID: "
                                + query.processDefinitionId()));

        return new ProcessDefinitionVersionView(
                v.versionNumber().value(),
                v.zeebeDeploymentKey().value(),
                v.zeebeProcessDefinitionKey().value(),
                v.deploySource().name().toLowerCase(),
                v.deployedBy(),
                null,
                v.deployedAt(),
                v.changeSummary() == null ? null : v.changeSummary().value(),
                v.bpmnContent().value());
    }

    @Override
    public List<ProcessDefinitionLookupView> lookup(LookupProcessDefinitionsQuery query) {
        return definitions.findAll(PageRequest.of(0, Math.max(1, Math.min(query.limit(), 50)))).stream()
                .map(e -> new ProcessDefinitionLookupView(
                        e.getId(),
                        e.getBpmnProcessId(),
                        e.getName(),
                        e.getLatestVersion(),
                        e.getOwnerTeamId() == null ? null
                                : teams.displayName(e.getOwnerTeamId())))
                .toList();
    }
}