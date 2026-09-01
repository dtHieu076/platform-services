package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.team.application.port.out.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Adapter thực thi đối soát Orphan Guard xuyên Module qua JdbcTemplate,
 * ngăn ngừa phụ thuộc tuần hoàn (Circular Dependency) giữa các Module.
 */
public final class JpaTeamOwnershipGuardAdapter implements TeamOwnershipGuardPort {

    private final JdbcTemplate jdbcTemplate;

    public JpaTeamOwnershipGuardAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
    }

    @Override
    public TeamOwnershipSummaryView summarize(UUID teamId) {
        if (teamId == null) {
            return new TeamOwnershipSummaryView(null, 0, 0, 0, false);
        }

        // 1. Đếm Process Definition chưa bị Archive
        Long processCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM process_definitions WHERE owner_team_id = ? AND archived_at IS NULL",
                Long.class,
                teamId
        );

        // 2. Đếm Service còn hiệu lực (chưa soft-delete)
        Long serviceCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM services WHERE owner_team_id = ? AND deleted_at IS NULL",
                Long.class,
                teamId
        );

        // 3. Đếm Topic đang tồn tại
        Long topicCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM topics WHERE owner_team_id = ?",
                Long.class,
                teamId
        );

        long safeProcess = processCount == null ? 0L : processCount;
        long safeService = serviceCount == null ? 0L : serviceCount;
        long safeTopic = topicCount == null ? 0L : topicCount;

        boolean blocked = safeProcess > 0 || safeService > 0 || safeTopic > 0;

        return new TeamOwnershipSummaryView(teamId, safeProcess, safeService, safeTopic, blocked);
    }
}
