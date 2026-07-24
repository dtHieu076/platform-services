package com.reportplatform.core.auditlog.infrastructure.readmodel;

import com.reportplatform.core.auditlog.application.port.out.AuditLogReadModel;
import com.reportplatform.core.auditlog.application.query.SearchAuditLogsQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.application.view.PageView;
import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditLogId;
import com.reportplatform.core.auditlog.domain.model.AuditResult;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class AuditLogReadModelAdapter implements AuditLogReadModel {

    private static final String SELECT_ONE = """
            SELECT id, occurred_at, actor_type, actor_id, actor_label,
                   action, result, target_type, target_id, error_code, metadata_json
              FROM audit_log
             WHERE id = ?
            """;

    private static final String COUNT_BASE = "SELECT COUNT(*) FROM audit_log WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, occurred_at, actor_type, actor_id, actor_label,
                   action, result, target_type, target_id, error_code, metadata_json
              FROM audit_log WHERE 1=1
            """;

    private final JdbcTemplate jdbc;

    public AuditLogReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<AuditLogView> findDetail(AuditLogId id) {
        return jdbc.query(SELECT_ONE, MAPPER, id.value()).stream().findFirst();
    }

    @Override
    public PageView<AuditLogView> search(SearchAuditLogsQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.actorType() != null) { w.append(" AND actor_type = ?"); args.add(q.actorType().name()); }
        if (q.actorId() != null)   { w.append(" AND actor_id = ?");   args.add(q.actorId()); }
        if (q.action() != null && !q.action().isBlank()) { w.append(" AND action = ?"); args.add(q.action()); }
        if (q.result() != null)     { w.append(" AND result = ?"); args.add(q.result().name()); }
        if (q.targetType() != null && !q.targetType().isBlank()) { w.append(" AND target_type = ?"); args.add(q.targetType()); }
        if (q.targetId() != null)   { w.append(" AND target_id = ?"); args.add(q.targetId()); }
        if (q.fromTime() != null)   { w.append(" AND occurred_at >= ?"); args.add(Timestamp.from(q.fromTime())); }
        if (q.toTime() != null)     { w.append(" AND occurred_at < ?");  args.add(Timestamp.from(q.toTime())); }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + w, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_BASE + w + " ORDER BY occurred_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize());
        args.add((long) q.page() * q.pageSize());
        List<AuditLogView> items = jdbc.query(pageSql, MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    private static final RowMapper<AuditLogView> MAPPER = (rs, i) -> new AuditLogView(
            rs.getObject("id", java.util.UUID.class),
            rs.getTimestamp("occurred_at").toInstant(),
            ActorType.valueOf(rs.getString("actor_type")),
            rs.getObject("actor_id", java.util.UUID.class),
            rs.getString("actor_label"),
            rs.getString("action"),
            AuditResult.valueOf(rs.getString("result")),
            rs.getString("target_type"),
            rs.getObject("target_id", java.util.UUID.class),
            rs.getString("error_code"),
            rs.getString("metadata_json")
    );
}
