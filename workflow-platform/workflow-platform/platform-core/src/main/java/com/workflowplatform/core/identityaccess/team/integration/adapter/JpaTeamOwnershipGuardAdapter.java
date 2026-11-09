package com.workflowplatform.core.identityaccess.team.integration.adapter;

import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.integration.port.TeamOwnershipGuardPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Adapter thực thi Orphan Guard qua JdbcTemplate, tránh phụ thuộc vòng giữa các module. */
@Component
@RequiredArgsConstructor
public final class JpaTeamOwnershipGuardAdapter implements TeamOwnershipGuardPort {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public TeamOwnershipSummaryResponse summarize(UUID teamId) {
        if (teamId == null) {
            return new TeamOwnershipSummaryResponse(null, 0, 0, 0, false);
        }

        Long processCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM process_definitions "
                        + "WHERE owner_team_id = ? AND archived_at IS NULL",
                Long.class,
                teamId);

        Long serviceCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM services WHERE owner_team_id = ? AND deleted_at IS NULL",
                Long.class,
                teamId);

        Long topicCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM topics WHERE owner_team_id = ?", Long.class, teamId);

        long safeProcess = processCount == null ? 0L : processCount;
        long safeService = serviceCount == null ? 0L : serviceCount;
        long safeTopic = topicCount == null ? 0L : topicCount;

        boolean blocked = safeProcess > 0 || safeService > 0 || safeTopic > 0;

        return new TeamOwnershipSummaryResponse(teamId, safeProcess, safeService, safeTopic, blocked);
    }
}