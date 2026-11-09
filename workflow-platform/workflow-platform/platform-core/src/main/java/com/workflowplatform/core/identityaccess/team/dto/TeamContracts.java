package com.workflowplatform.core.identityaccess.team.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TeamContracts {

    private TeamContracts() {
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    public record CreateTeamRequest(
            @Size(max = 64, message = "Slug tối đa 64 ký tự") String name,
            @NotBlank(message = "Tên hiển thị Team không được để trống") @Size(min = 2, max = 120, message = "Tên hiển thị Team phải từ 2 đến 120 ký tự") String displayName,
            @Size(max = 500, message = "Mô tả Team không được vượt quá 500 ký tự") String description) {
    }

    public record UpdateTeamRequest(
            @NotBlank(message = "Tên hiển thị Team không được để trống") @Size(min = 2, max = 120, message = "Tên hiển thị Team phải từ 2 đến 120 ký tự") String displayName,
            @Size(max = 500, message = "Mô tả Team không được vượt quá 500 ký tự") String description) {
    }

    public record DeleteTeamRequest(
            @NotBlank(message = "Lý do xóa Team là bắt buộc") @Size(min = 10, message = "Lý do xóa phải có độ dài tối thiểu 10 ký tự") String reason,
            @NotNull(message = "Cờ xác nhận rủi ro là bắt buộc") Boolean confirmRisk,
            @NotBlank(message = "Mã slug đối soát không được để trống") String slugConfirmation) {
    }

    public record ListTeamsRequest(
            Integer page, Integer pageSize, String search, String status, String sortBy, String sortDir) {

        public static final int DEFAULT_PAGE = 1;
        public static final int DEFAULT_PAGE_SIZE = 20;
        public static final String DEFAULT_STATUS = "active";
        public static final String DEFAULT_SORT_BY = "createdAt";
        public static final String DEFAULT_SORT_DIR = "desc";

        public int safePage() {
            return page == null || page < 1 ? DEFAULT_PAGE : page;
        }

        public int safePageSize() {
            return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
        }

        public String safeStatus() {
            return status == null || status.isBlank() ? DEFAULT_STATUS : status;
        }

        public String safeSortBy() {
            return sortBy == null || sortBy.isBlank() ? DEFAULT_SORT_BY : sortBy;
        }

        public String safeSortDir() {
            return sortDir == null || sortDir.isBlank() ? DEFAULT_SORT_DIR : sortDir;
        }
    }

    // ============================================================
    // RESPONSES
    // ============================================================

    public record TeamDetailResponse(
            UUID id,
            String name,
            String displayName,
            String description,
            TeamOwnershipSummaryResponse ownership,
            boolean deleted,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record TeamListItemResponse(
            UUID id,
            String name,
            String displayName,
            String description,
            String status,
            Instant createdAt,
            Instant updatedAt,
            Instant deletedAt) {
    }

    public record TeamLookupResponse(UUID id, String name, String displayName) {
    }

    public record TeamOwnershipSummaryResponse(
            UUID teamId, long processCount, long serviceCount, long topicCount, boolean deletionBlocked) {
    }

    public record TeamPageResponse(
            List<TeamListItemResponse> items,
            TeamPaginationResponse pagination,
            TeamSortResponse sort,
            TeamFilterResponse filter) {

        public TeamPageResponse {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record TeamPaginationResponse(
            int page,
            int pageSize,
            long totalItems,
            int totalPages,
            boolean hasPrevious,
            boolean hasNext) {
    }

    public record TeamSortResponse(String sortBy, String sortDir) {
    }

    public record TeamFilterResponse(String search, String status) {
    }
}