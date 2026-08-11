package com.reportplatform.core.admin.infrastructure.readmodel;

import com.reportplatform.core.admin.application.port.out.AdminReadModel;
import com.reportplatform.core.admin.application.query.ListAdminsQuery;
import com.reportplatform.core.admin.application.view.AdminSummaryView;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.application.view.PageView;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public final class AdminReadModelAdapter implements AdminReadModel {
    private static final String SELECT_DETAIL_BY_ID = """
            SELECT id, username, display_name, role, tenant_id, status, created_at, updated_at
              FROM admin_user
             WHERE id = ?
            """;
    private static final String COUNT_BASE = "SELECT COUNT(*) FROM admin_user WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, username, display_name, role, tenant_id, status, created_at
              FROM admin_user WHERE 1=1
            """;
    private final JdbcTemplate jdbc;
    public AdminReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }
    @Override
    public Optional<AdminView> findDetail(AdminId id) {
        List<AdminView> res = jdbc.query(SELECT_DETAIL_BY_ID, DETAIL_MAPPER, id.value());
        return res.stream().findFirst();
    }
    @Override
    public PageView<AdminSummaryView> search(ListAdminsQuery q) {
        StringBuilder where = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.keyword() != null && !q.keyword().isBlank()) {
            where.append(" AND (LOWER(username) LIKE ? OR LOWER(display_name) LIKE ?)");
            String kw = "%" + q.keyword().toLowerCase() + "%";
            args.add(kw); args.add(kw);
        }
        if (q.status() != null) { where.append(" AND status = ?"); args.add(q.status().name()); }
        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + where, Long.class, args.toArray())
        ).orElse(0L);
        String pageSql = SELECT_BASE + where + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize());
        args.add((long) q.page() * q.pageSize());
        List<AdminSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }
    private static final RowMapper<AdminSummaryView> SUMMARY_MAPPER = (rs, i) -> new AdminSummaryView(
            rs.getObject("id", UUID.class),
            rs.getString("username"),
            rs.getString("display_name"),
            AdminRole.valueOf(rs.getString("role")),
            rs.getObject("tenant_id", UUID.class),
            AdminStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant()
    );
    private static final RowMapper<AdminView> DETAIL_MAPPER = (rs, i) -> new AdminView(
            rs.getObject("id", UUID.class),
            rs.getString("username"),
            rs.getString("display_name"),
            AdminRole.valueOf(rs.getString("role")),
            rs.getObject("tenant_id", UUID.class),
            AdminStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );
}
