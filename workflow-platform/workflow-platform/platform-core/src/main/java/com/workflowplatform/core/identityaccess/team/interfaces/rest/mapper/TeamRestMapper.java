package com.workflowplatform.core.identityaccess.team.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.team.application.command.CreateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.command.DeleteTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.command.UpdateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.query.ListTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.query.TeamLifecycleStatus;
import com.workflowplatform.core.identityaccess.team.application.query.TeamSortDirection;
import com.workflowplatform.core.identityaccess.team.application.query.TeamSortField;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamFilterView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamListItemView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamListView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamLookupView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamPaginationView;
import com.workflowplatform.core.identityaccess.team.application.view.TeamSortView;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.request.CreateTeamRequest;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.request.DeleteTeamRequest;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.request.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.request.UpdateTeamRequest;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamFilterResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamListItemResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamListResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamPaginationResponse;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.TeamSortResponse;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.error.ValidationError;
import com.workflowplatform.core.shared.interfaces.rest.response.ResponseMeta;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class TeamRestMapper {

    private static final Set<Integer> ALLOWED_PAGE_SIZES = Set.of(20, 50, 100);

    private static final int MAX_SEARCH_LENGTH = 120;

    public CreateTeamCommand toCommand(CreateTeamRequest request) {
        if (request == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Dữ liệu tạo Team không được null.",
                    List.of(ValidationError.of("request", "Dữ liệu tạo Team là bắt buộc.", null)));
        }

        return new CreateTeamCommand(request.name(), request.displayName(), request.description());
    }

    public UpdateTeamCommand toCommand(UUID teamId, UpdateTeamRequest request) {
        if (request == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Dữ liệu cập nhật Team không được null.",
                    List.of(ValidationError.of("request", "Dữ liệu cập nhật Team là bắt buộc.", null)));
        }

        return new UpdateTeamCommand(teamId, request.displayName(), request.description());
    }

    public DeleteTeamCommand toCommand(UUID teamId, DeleteTeamRequest request) {
        if (request == null) {
            return new DeleteTeamCommand(teamId, null, false, null);
        }

        return new DeleteTeamCommand(teamId, request.reason(), Boolean.TRUE.equals(request.confirmRisk()), request.slugConfirmation());
    }

    public ListTeamsQuery toQuery(ListTeamsRequest request) {
        ListTeamsRequest safeRequest = request == null ? new ListTeamsRequest(null, null, null, null, null, null) : request;

        int page = safeRequest.page() == null ? ListTeamsRequest.DEFAULT_PAGE : safeRequest.page();

        int pageSize = safeRequest.pageSize() == null ? ListTeamsRequest.DEFAULT_PAGE_SIZE : safeRequest.pageSize();

        String search = normalizeSearch(safeRequest.search());

        String status = defaultValue(safeRequest.status(), ListTeamsRequest.DEFAULT_STATUS);

        String sortBy = defaultValue(safeRequest.sortBy(), ListTeamsRequest.DEFAULT_SORT_BY);

        String sortDir = defaultValue(safeRequest.sortDir(), ListTeamsRequest.DEFAULT_SORT_DIR);

        validatePage(page);
        validatePageSize(pageSize);
        validateSearch(search);

        return new ListTeamsQuery(page, pageSize, search, toLifecycleStatus(status), toSortField(sortBy), toSortDirection(sortDir));
    }

    public TeamDetailResponse toResponse(TeamDetailView view) {
        if (view == null) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Kết quả chi tiết Team không được null.");
        }

        return new TeamDetailResponse(view.id(), view.name(), view.displayName(), view.description(), toResponse(view.ownership()),
                view.deleted(), view.createdAt(), view.updatedAt());
    }

    public TeamOwnershipSummaryResponse toResponse(TeamOwnershipSummaryView view) {
        if (view == null) {
            return null;
        }

        return new TeamOwnershipSummaryResponse(view.teamId(), view.processCount(), view.serviceCount(), view.topicCount(),
                view.deletionBlocked());
    }

    public TeamLookupResponse toResponse(TeamLookupView view) {
        if (view == null) {
            return null;
        }

        return new TeamLookupResponse(view.id(), view.name(), view.displayName());
    }

    public TeamListResponse toResponse(TeamListView view) {
        if (view == null) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Kết quả danh sách Team không được null.");
        }

        return new TeamListResponse(true, view.items().stream().map(this::toResponse).toList(), toResponse(view.pagination()),
                toResponse(view.sort()), toResponse(view.filter()), ResponseMeta.of(UUID.randomUUID().toString(), Instant.now()));
    }

    public TeamListItemResponse toResponse(TeamListItemView view) {
        if (view == null) {
            return null;
        }

        return new TeamListItemResponse(view.id(), view.name(), view.displayName(), view.description(), view.status(), view.createdAt(),
                view.updatedAt(), view.deletedAt());
    }

    public TeamPaginationResponse toResponse(TeamPaginationView view) {
        if (view == null) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Thông tin phân trang Team không được null.");
        }

        return new TeamPaginationResponse(view.page(), view.pageSize(), view.totalItems(), view.totalPages(), view.hasPrevious(),
                view.hasNext());
    }

    public TeamSortResponse toResponse(TeamSortView view) {
        if (view == null) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Thông tin sắp xếp Team không được null.");
        }

        return new TeamSortResponse(view.sortBy(), view.sortDir());
    }

    public TeamFilterResponse toResponse(TeamFilterView view) {
        if (view == null) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Thông tin lọc Team không được null.");
        }

        return new TeamFilterResponse(view.search(), view.status());
    }

    private TeamLifecycleStatus toLifecycleStatus(String value) {
        String normalized = normalizeEnumValue(value);

        return switch (normalized) {
            case "active" -> TeamLifecycleStatus.ACTIVE;
            case "deleted" -> TeamLifecycleStatus.DELETED;
            case "all" -> TeamLifecycleStatus.ALL;
            default -> throw validationException("status", value, "Trạng thái Team phải là active, deleted hoặc all.");
        };
    }

    private TeamSortField toSortField(String value) {
        String normalized = value == null ? "" : value.trim();

        return switch (normalized) {
            case "name" -> TeamSortField.NAME;
            case "displayName" -> TeamSortField.DISPLAY_NAME;
            case "createdAt" -> TeamSortField.CREATED_AT;
            case "updatedAt" -> TeamSortField.UPDATED_AT;
            default -> throw validationException("sortBy", value, "Trường sắp xếp Team không hợp lệ.");
        };
    }

    private TeamSortDirection toSortDirection(String value) {
        String normalized = normalizeEnumValue(value);

        return switch (normalized) {
            case "asc" -> TeamSortDirection.ASC;
            case "desc" -> TeamSortDirection.DESC;
            default -> throw validationException("sortDir", value, "Hướng sắp xếp phải là asc hoặc desc.");
        };
    }

    private void validatePage(int page) {
        if (page < 1) {
            throw validationException("page", page, "Trang phải lớn hơn hoặc bằng 1.");
        }
    }

    private void validatePageSize(int pageSize) {
        if (!ALLOWED_PAGE_SIZES.contains(pageSize)) {
            throw validationException("pageSize", pageSize, "Kích thước trang phải là 20, 50 hoặc 100.");
        }
    }

    private void validateSearch(String search) {
        if (search != null && search.length() > MAX_SEARCH_LENGTH) {
            throw validationException("search", search, "Từ khóa tìm kiếm không được vượt quá 120 ký tự.");
        }
    }

    private String normalizeSearch(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.replaceAll("\\s+", " ").trim();

        return normalized.isEmpty() ? null : normalized;
    }

    private String defaultValue(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.trim();
    }

    private String normalizeEnumValue(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private BusinessException validationException(String field, Object rejectedValue, String message) {
        return BusinessException.of(ErrorCode.VALIDATION_ERROR, "Tham số truy vấn không hợp lệ.",
                List.of(ValidationError.of(field, message, rejectedValue)));
    }
}