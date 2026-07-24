package com.reportplatform.core.dashboard.infrastructure.stats;

import com.reportplatform.core.dashboard.application.port.out.TenantStatsPort;
import com.reportplatform.core.dashboard.application.view.TenantStatsView;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * §8.1 / CQRS BFF — Adapter impl {@link TenantStatsPort}.
 * Đọc trực tiếp bảng projection {@code tenant} (count group by status). Read-only.
 * Xem ghi chú trade-off ở {@link JobStatsAdapter}.
 */
public final class TenantStatsAdapter implements TenantStatsPort {

    private final JdbcTemplate jdbc;

    public TenantStatsAdapter(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc);
    }

    @Override
    public TenantStatsView countByStatus() {
        Map<String, Long> counts = new HashMap<>();
        jdbc.query("SELECT status, COUNT(*) AS cnt FROM tenant GROUP BY status", rs -> {
            counts.put(rs.getString("status"), rs.getLong("cnt"));
        });

        long active = counts.getOrDefault("ACTIVE", 0L);
        long suspended = counts.getOrDefault("SUSPENDED", 0L);
        long archived = counts.getOrDefault("ARCHIVED", 0L);
        long total = active + suspended + archived;

        return new TenantStatsView(total, active, suspended, archived);
    }
}
