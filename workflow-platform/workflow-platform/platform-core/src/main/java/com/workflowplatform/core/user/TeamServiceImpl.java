package com.workflowplatform.core.user;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.integration.ServiceRepository;
import com.workflowplatform.core.processdefinition.ProcessDefinitionRepository;
import com.workflowplatform.core.user.dto.CreateTeamRequest;
import com.workflowplatform.core.user.dto.TeamResponse;
import com.workflowplatform.core.user.dto.UpdateTeamRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Instant;
import java.util.UUID;

/** Implements team CRUD, the base scoping unit for UC-08/UC-50. */
@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;
    private final ServiceRepository serviceRepository;

    @Override
    @Transactional
    public TeamResponse create(CreateTeamRequest request) {
        // Step 1: persist the new team
        TeamEntity entity = new TeamEntity();
        entity.setName(request.getName());
        entity.setDisplayName(request.getDisplayName());
        entity.setDescription(request.getDescription());
        entity = teamRepository.save(entity);
        return toResponse(entity);
    }

    @Override
    public PageResponse<TeamResponse> list(Integer page, Integer pageSize, String search) {
        // Step 1: build the search specification, excluding soft-deleted teams
        Specification<TeamEntity> spec = (root, query, cb) -> cb.isNull(root.get("deletedAt"));
        if (search != null && !search.isBlank()) {
            spec = spec.and(
                    (root, query, cb) -> cb.like(cb.lower(root.get("displayName")), "%" + search.toLowerCase() + "%"));
        }
        var pageResult = teamRepository.findAll(spec, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    public TeamResponse getById(UUID id) {
        return toResponse(loadOrThrow(id));
    }

    @Override
    @Transactional
    public TeamResponse update(UUID id, UpdateTeamRequest request) {
        TeamEntity entity = loadOrThrow(id);
        if (request.getDisplayName() != null)
            entity.setDisplayName(request.getDisplayName());
        if (request.getDescription() != null)
            entity.setDescription(request.getDescription());
        teamRepository.save(entity);
        return toResponse(entity);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        // Step 1: Load the targeted team entity
        TeamEntity entity = loadOrThrow(id);

        // Step 2: Guard against orphaning processes or services still owned by this
        // team
        boolean hasOwnedProcesses = processDefinitionRepository.existsByOwnerTeamIdAndArchivedAtIsNull(id);
        boolean hasOwnedServices = serviceRepository.existsByOwnerTeamIdAndDeletedAtIsNull(id);
        if (hasOwnedProcesses || hasOwnedServices) {
            throw BusinessException.of(ErrorCode.OWNER_TEAM_ORPHAN_RISK,
                    "Team still owns process definitions or services; reassign ownership before deleting");
        }

        // Step 3: Execute soft-deletion using Instant timestamp
        entity.setDeletedAt(Instant.now());
        teamRepository.save(entity);
    }

    private TeamEntity loadOrThrow(UUID id) {
        return teamRepository.findById(id)
                .filter(t -> t.getDeletedAt() == null)
                .orElseThrow(() -> BusinessException.of(ErrorCode.TEAM_NOT_FOUND, "Team not found"));
    }

    private TeamResponse toResponse(TeamEntity entity) {
        TeamResponse dto = new TeamResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDisplayName(entity.getDisplayName());
        dto.setDescription(entity.getDescription());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
