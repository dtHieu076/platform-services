package com.workflowplatform.core.identityaccess.team.service.impl;

import com.workflowplatform.core.identityaccess.team.dto.request.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamFilterResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamListItemResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamPageResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamPaginationResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamSortResponse;
import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;
import com.workflowplatform.core.identityaccess.team.integration.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.mapper.TeamMapper;
import com.workflowplatform.core.identityaccess.team.repository.TeamRepository;
import com.workflowplatform.core.identityaccess.team.repository.specification.TeamSpecification;
import com.workflowplatform.core.identityaccess.team.service.TeamQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamQueryServiceImpl implements TeamQueryService {

  private final TeamRepository repo;
  private final TeamOwnershipGuardPort ownership;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public TeamPageResponse list(ListTeamsRequest request) {
    Objects.requireNonNull(request, "request");

    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            buildSort(request.safeSortBy(), request.safeSortDir()));

    var spec = TeamSpecification.fromRequest(request);
    Page<TeamEntity> page = repo.findAll(spec, pageable);

    List<TeamListItemResponse> items =
        page.getContent().stream().map(TeamMapper::toListItem).toList();

    TeamPaginationResponse pagination =
        new TeamPaginationResponse(
            page.getNumber() + 1,
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.hasPrevious(),
            page.hasNext());

    TeamSortResponse sort = new TeamSortResponse(request.safeSortBy(), request.safeSortDir());

    TeamFilterResponse filter = new TeamFilterResponse(request.search(), request.safeStatus());

    return new TeamPageResponse(items, pagination, sort, filter);
  }

  // ============================================================
  // 2. DETAIL
  // ============================================================

  @Override
  public TeamDetailResponse detail(UUID teamId) {
    Objects.requireNonNull(teamId, "teamId");

    TeamEntity entity =
        repo.findById(teamId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.TEAM_NOT_FOUND_OR_DELETED, "Không tìm thấy hồ sơ Team yêu cầu."));

    return TeamMapper.toDetail(entity, ownership.summarize(teamId));
  }

  // ============================================================
  // 3. LOOKUP
  // ============================================================

  @Override
  public List<TeamLookupResponse> lookup(String search, int limit) {
    int safeLimit = limit <= 0 ? 20 : Math.min(limit, 50);
    String normalizedSearch = search == null || search.isBlank() ? null : search.trim();

    var pageable = PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.ASC, "displayName"));

    return repo.searchActive(normalizedSearch, pageable).getContent().stream()
        .map(TeamMapper::toLookup)
        .toList();
  }

  // ============================================================
  // 4. OWNERSHIP SUMMARY
  // ============================================================

  @Override
  public TeamOwnershipSummaryResponse ownershipSummary(UUID teamId) {
    Objects.requireNonNull(teamId, "teamId");
    return ownership.summarize(teamId);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Sort buildSort(String sortBy, String sortDir) {
    String property =
        switch (sortBy) {
          case "name", "displayName", "createdAt", "updatedAt" -> sortBy;
          default -> "createdAt";
        };
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
  }
}
