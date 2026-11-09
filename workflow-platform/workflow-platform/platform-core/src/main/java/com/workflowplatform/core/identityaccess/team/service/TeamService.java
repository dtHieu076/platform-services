package com.workflowplatform.core.identityaccess.team.service;

import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.CreateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.DeleteTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamFilterResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamListItemResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamPageResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamPaginationResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamSortResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.UpdateTeamRequest;
import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;
import com.workflowplatform.core.identityaccess.team.integration.port.TeamAuditPort;
import com.workflowplatform.core.identityaccess.team.integration.port.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.mapper.TeamMapper;
import com.workflowplatform.core.identityaccess.team.repository.TeamRepository;
import com.workflowplatform.core.identityaccess.team.repository.specification.TeamSpecification;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import java.text.Normalizer;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamService {

    private static final String TEAM_SCOPE_CACHE_PREFIX = "team-scope:";
    private static final int DELETE_REASON_MIN_LENGTH = 10;
    private static final int SLUG_MAX_LENGTH = 64;
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGE_HYPHENS = Pattern.compile("^-+|-+$");

    private final TeamRepository repo;
    private final TeamOwnershipGuardPort ownership;
    private final TeamAuditPort audit;
    private final CachePort cache;
    private final ClockPort clock;
    private final ActorContextPort actorContext;

    // ============================================================
    // COMMAND — CREATE
    // ============================================================

    public TeamDetailResponse create(CreateTeamRequest request) {
        Objects.requireNonNull(request, "request");
        UUID organizationId = actorContext.requireCurrentOrganizationId();
        Instant now = clock.now();

        String rawSlug = (request.name() == null || request.name().isBlank())
                ? slugify(request.displayName())
                : request.name().trim();

        if (repo.existsByNameAndOrganizationId(rawSlug, organizationId)) {
            throw BusinessException.of(
                    ErrorCode.TEAM_SLUG_ALREADY_EXISTS,
                    "Mã slug định danh Team đã tồn tại trên hệ thống. Vui lòng chọn slug khác.");
        }

        TeamEntity saved = repo.save(
                TeamEntity.createNew(
                        organizationId, rawSlug, request.displayName(), request.description(), now));

        Map<String, Object> afterState = new HashMap<>();
        afterState.put("slug", saved.getName());
        afterState.put("displayName", saved.getDisplayName());
        afterState.put("description", saved.getDescription());

        audit.teamCreated(
                currentActorId(), saved.getId(), saved.getName(), saved.getDisplayName(), afterState);

        return TeamMapper.toDetail(
                saved, new TeamOwnershipSummaryResponse(saved.getId(), 0, 0, 0, false));
    }

    // ============================================================
    // COMMAND — UPDATE
    // ============================================================

    public TeamDetailResponse update(UUID teamId, UpdateTeamRequest request) {
        Objects.requireNonNull(request, "request");
        UUID organizationId = actorContext.requireCurrentOrganizationId();

        TeamEntity existing = loadActiveForOrg(teamId, organizationId);

        String currentDesc = existing.getDescription() == null ? "" : existing.getDescription();
        String newDesc = request.description() == null ? "" : request.description().trim();
        String currentDisplayName = existing.getDisplayName();
        String newDisplayName = request.displayName() == null
                ? ""
                : request.displayName().replaceAll("\\s+", " ").trim();

        if (currentDisplayName.equals(newDisplayName) && currentDesc.equals(newDesc)) {
            return TeamMapper.toDetail(existing, ownership.summarize(existing.getId()));
        }

        Map<String, Object> beforeState = new HashMap<>();
        beforeState.put("displayName", currentDisplayName);
        beforeState.put("description", currentDesc);

        existing.update(newDisplayName, newDesc);
        TeamEntity saved = repo.save(existing);

        Map<String, Object> afterState = new HashMap<>();
        afterState.put("displayName", saved.getDisplayName());
        afterState.put("description", newDesc);

        audit.teamUpdated(
                currentActorId(), saved.getId(), saved.getDisplayName(), beforeState, afterState);

        return TeamMapper.toDetail(saved, ownership.summarize(saved.getId()));
    }

    // ============================================================
    // COMMAND — DELETE
    // ============================================================

    public void delete(UUID teamId, DeleteTeamRequest request) {
        Objects.requireNonNull(request, "request");
        UUID organizationId = actorContext.requireCurrentOrganizationId();

        TeamEntity team = loadActiveForOrg(teamId, organizationId);

        validateHighRiskConfirmation(
                request.reason(),
                Boolean.TRUE.equals(request.confirmRisk()),
                request.slugConfirmation(),
                team.getName());

        TeamOwnershipSummaryResponse summary = ownership.summarize(teamId);
        if (summary.deletionBlocked()) {
            throw BusinessException.of(
                    ErrorCode.OWNER_TEAM_ORPHAN_RISK,
                    "Không thể chấm dứt vòng đời Team: Team vẫn còn sở hữu "
                            + "các Process Definition, Service hoặc Topic đang hoạt động.");
        }

        team.delete(clock.now());
        repo.save(team);
        cache.evict(TEAM_SCOPE_CACHE_PREFIX + teamId);
        audit.teamDeleted(currentActorId(), teamId, team.getName(), request.reason());
    }

    // ============================================================
    // QUERY — LIST
    // ============================================================

    @Transactional(readOnly = true)
    public TeamPageResponse list(ListTeamsRequest request) {
        Objects.requireNonNull(request, "request");
        UUID organizationId = actorContext.requireCurrentOrganizationId();

        var pageable = PageRequest.of(
                request.safePage() - 1,
                request.safePageSize(),
                buildSort(request.safeSortBy(), request.safeSortDir()));

        var spec = TeamSpecification.fromRequest(organizationId, request);
        Page<TeamEntity> page = repo.findAll(spec, pageable);

        List<TeamListItemResponse> items = page.getContent().stream().map(TeamMapper::toListItem).toList();

        TeamPaginationResponse pagination = new TeamPaginationResponse(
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
    // QUERY — DETAIL
    // ============================================================

    @Transactional(readOnly = true)
    public TeamDetailResponse detail(UUID teamId) {
        Objects.requireNonNull(teamId, "teamId");
        UUID organizationId = actorContext.requireCurrentOrganizationId();

        TeamEntity entity = repo.findByIdAndOrganizationIdAndDeletedAtIsNull(teamId, organizationId)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.TEAM_NOT_FOUND_OR_DELETED,
                                "Không tìm thấy hồ sơ Team yêu cầu."));

        return TeamMapper.toDetail(entity, ownership.summarize(teamId));
    }

    // ============================================================
    // QUERY — LOOKUP
    // ============================================================

    @Transactional(readOnly = true)
    public List<TeamLookupResponse> lookup(String search, int limit) {
        UUID organizationId = actorContext.requireCurrentOrganizationId();

        int safeLimit = limit <= 0 ? 20 : Math.min(limit, 50);
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();

        var pageable = PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.ASC, "displayName"));

        return repo.searchActive(organizationId, normalizedSearch, pageable).getContent().stream()
                .map(TeamMapper::toLookup)
                .toList();
    }

    // ============================================================
    // QUERY — OWNERSHIP SUMMARY
    // ============================================================

    @Transactional(readOnly = true)
    public TeamOwnershipSummaryResponse ownershipSummary(UUID teamId) {
        Objects.requireNonNull(teamId, "teamId");
        UUID organizationId = actorContext.requireCurrentOrganizationId();

        repo.findByIdAndOrganizationIdAndDeletedAtIsNull(teamId, organizationId)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.TEAM_NOT_FOUND_OR_DELETED, "Không tìm thấy hồ sơ Team yêu cầu."));

        return ownership.summarize(teamId);
    }

    // ============================================================
    // INTERNAL — validation (inlined từ policies)
    // ============================================================

    private void validateHighRiskConfirmation(
            String reason, boolean confirmRisk, String confirmationSlug, String actualSlug) {

        if (reason == null || reason.trim().length() < DELETE_REASON_MIN_LENGTH) {
            throw BusinessException.of(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Lý do xóa Team là bắt buộc và phải có độ dài tối thiểu "
                            + DELETE_REASON_MIN_LENGTH
                            + " ký tự.");
        }

        if (!confirmRisk) {
            throw BusinessException.of(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Bắt buộc đánh dấu xác nhận đã hiểu rõ hậu quả thao tác trước khi xóa Team.");
        }

        if (confirmationSlug == null || confirmationSlug.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Bắt buộc nhập lại mã slug của Team để đối soát xác nhận xóa.");
        }

        String normalizedConfirmation = confirmationSlug.trim().toLowerCase(Locale.ROOT);
        String normalizedActual = actualSlug == null ? "" : actualSlug.trim().toLowerCase(Locale.ROOT);

        if (!normalizedConfirmation.equals(normalizedActual)) {
            throw BusinessException.of(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Mã slug đối soát không trùng khớp với Team mục tiêu.");
        }
    }

    // ============================================================
    // INTERNAL — helpers
    // ============================================================

    private UUID currentActorId() {
        return actorContext.requireCurrentActor().id();
    }

    private TeamEntity loadActiveForOrg(UUID teamId, UUID organizationId) {
        return repo.findByIdAndOrganizationIdAndDeletedAtIsNull(teamId, organizationId)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.TEAM_NOT_FOUND_OR_DELETED, "Team không tồn tại trên hệ thống."));
    }

    private static Sort buildSort(String sortBy, String sortDir) {
        String property = switch (sortBy) {
            case "name", "displayName", "createdAt", "updatedAt" -> sortBy;
            default -> "createdAt";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
    }

    /**
     * Slugify từ display name — giữ nguyên logic cũ (bỏ dấu tiếng Việt, chuẩn hoá NFD,
     * thay ký tự không phải alphanumeric bằng dấu gạch nối, cắt biên).
     */
    private static String slugify(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.INVALID_TEAM_NAME, "Tên hiển thị là bắt buộc để sinh slug định danh.");
        }

        String decomposed = Normalizer.normalize(displayName.trim(), Normalizer.Form.NFD);
        String withoutMarks = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        String asciiVietnamese = withoutMarks.replace('đ', 'd').replace('Đ', 'D');

        String slug = NON_ALPHANUMERIC.matcher(asciiVietnamese.toLowerCase(Locale.ROOT)).replaceAll("-");
        slug = EDGE_HYPHENS.matcher(slug).replaceAll("");

        if (slug.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.INVALID_TEAM_SLUG,
                    "Không thể tự động sinh slug từ tên hiển thị. Vui lòng nhập slug thủ công.");
        }

        return slug.length() > SLUG_MAX_LENGTH ? slug.substring(0, SLUG_MAX_LENGTH) : slug;
    }
}