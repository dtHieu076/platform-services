package com.workflowplatform.core.identityaccess.team.service.impl;

import com.workflowplatform.core.identityaccess.team.dto.request.CreateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.DeleteTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.UpdateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;
import com.workflowplatform.core.identityaccess.team.integration.TeamAuditPort;
import com.workflowplatform.core.identityaccess.team.integration.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.mapper.TeamMapper;
import com.workflowplatform.core.identityaccess.team.policy.TeamCreationPolicy;
import com.workflowplatform.core.identityaccess.team.policy.TeamDeletePolicy;
import com.workflowplatform.core.identityaccess.team.policy.TeamSlugPolicy;
import com.workflowplatform.core.identityaccess.team.repository.TeamRepository;
import com.workflowplatform.core.identityaccess.team.service.TeamCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamCommandServiceImpl implements TeamCommandService {

  private static final String TEAM_SCOPE_CACHE_PREFIX = "team-scope:";

  private final TeamRepository repo;
  private final TeamOwnershipGuardPort ownership;
  private final TeamAuditPort audit;
  private final TeamSlugPolicy slugPolicy;
  private final TeamCreationPolicy creationPolicy;
  private final TeamDeletePolicy deletePolicy;
  private final CachePort cache;
  private final ClockPort clock;

  // ============================================================
  // 1. CREATE
  // ============================================================

  @Override
  public TeamDetailResponse create(CreateTeamRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");

    Instant now = clock.now();

    // 1. Xác định slug: nếu user nhập → dùng; nếu không → sinh từ displayName
    String rawSlug =
        (request.name() == null || request.name().isBlank())
            ? slugPolicy.slugify(request.displayName())
            : request.name().trim();

    // 2. Unique check
    creationPolicy.validateUniqueSlug(repo.existsByName(rawSlug));

    // 3. Tạo entity (validate displayName + description + slug format)
    TeamEntity saved =
        repo.save(TeamEntity.createNew(rawSlug, request.displayName(), request.description(), now));

    // 4. Audit
    Map<String, Object> afterState = new HashMap<>();
    afterState.put("slug", saved.getName());
    afterState.put("displayName", saved.getDisplayName());
    afterState.put("description", saved.getDescription());

    audit.teamCreated(actorId, saved.getId(), saved.getName(), saved.getDisplayName(), afterState);

    // 5. Response (ownership mới tạo = 0)
    return TeamMapper.toDetail(
        saved, new TeamOwnershipSummaryResponse(saved.getId(), 0, 0, 0, false));
  }

  // ============================================================
  // 2. UPDATE
  // ============================================================

  @Override
  public TeamDetailResponse update(UUID teamId, UpdateTeamRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");

    TeamEntity existing =
        repo.findById(teamId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.TEAM_NOT_FOUND_OR_DELETED, "Team không tồn tại trên hệ thống."));

    // No-op update (E7 / BR-UR09-11): nếu không đổi gì → trả về luôn
    String currentDesc = existing.getDescription() == null ? "" : existing.getDescription();
    String newDesc = request.description() == null ? "" : request.description().trim();
    String currentDisplayName = existing.getDisplayName();
    String newDisplayName =
        request.displayName() == null ? "" : request.displayName().replaceAll("\\s+", " ").trim();

    if (currentDisplayName.equals(newDisplayName) && currentDesc.equals(newDesc)) {
      return TeamMapper.toDetail(existing, ownership.summarize(existing.getId()));
    }

    // Snapshot beforeState
    Map<String, Object> beforeState = new HashMap<>();
    beforeState.put("displayName", currentDisplayName);
    beforeState.put("description", currentDesc);

    // Entity tự check `deleted` + validate field
    existing.update(newDisplayName, newDesc);
    TeamEntity saved = repo.save(existing);

    // Snapshot afterState
    Map<String, Object> afterState = new HashMap<>();
    afterState.put("displayName", saved.getDisplayName());
    afterState.put("description", newDesc);

    audit.teamUpdated(actorId, saved.getId(), saved.getDisplayName(), beforeState, afterState);

    return TeamMapper.toDetail(saved, ownership.summarize(saved.getId()));
  }

  // ============================================================
  // 3. DELETE
  // ============================================================

  @Override
  public void delete(UUID teamId, DeleteTeamRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");

    TeamEntity team =
        repo.findById(teamId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.TEAM_NOT_FOUND_OR_DELETED,
                        "Team không tồn tại hoặc đã bị xóa mềm trước đó."));

    if (team.isDeleted()) {
      throw BusinessException.of(ErrorCode.TEAM_ALREADY_DELETED, "Team đã kết thúc vòng đời.");
    }

    // 1. Xác nhận rủi ro cao (BR-003 / BR-UR09-09)
    deletePolicy.validateHighRiskConfirmation(
        request.reason(),
        Boolean.TRUE.equals(request.confirmRisk()),
        request.slugConfirmation(),
        team.getName());

    // 2. Orphan Guard (BR-UR09-06)
    TeamOwnershipSummaryResponse summary = ownership.summarize(teamId);
    deletePolicy.validateOrphanGuard(
        summary.processCount() > 0, summary.serviceCount() > 0, summary.topicCount() > 0);

    // 3. Soft-delete
    team.delete(clock.now());
    repo.save(team);

    // 4. Evict cache team scope (BR-UR09-08)
    cache.evict(TEAM_SCOPE_CACHE_PREFIX + teamId);

    // 5. Audit
    audit.teamDeleted(actorId, teamId, team.getName(), request.reason());
  }
}
