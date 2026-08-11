package com.reportplatform.core.sharepermission.infrastructure.readmodel;

import com.reportplatform.core.sharepermission.application.port.out.SharePermissionReadModel;
import com.reportplatform.core.sharepermission.application.query.CheckPermissionQuery;
import com.reportplatform.core.sharepermission.application.query.ListSharePermissionsQuery;
import com.reportplatform.core.sharepermission.application.view.PageView;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class SharePermissionReadModelAdapter implements SharePermissionReadModel {

    private static final String SELECT_ONE = """
            SELECT id, owner_tenant_id, grantee_tenant_id, definition_id,
                   permission_type, status, granted_at, revoked_at, expires_at
              FROM share_permission WHERE id = ?
            """;

    private static final String COUNT_BASE = "SELECT COUNT(*) FROM share_permission WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, owner_tenant_id, grantee_tenant_id, definition_id,
                   permission_type, status, granted_at, revoked_at, expires_at
              FROM share_permission WHERE 1=1
            """;

    /**
     * US-16: chỉ pass khi ACTIVE + CHƯA hết hạn + type khớp (EXECUTE ⊇ VIEW).
     * Lọc hết hạn ngay tại DB bằng now() (hot path).
     */
    private static final String CHECK_PERMISSION = """
            SELECT COUNT(*) FROM share_permission
             WHERE grantee_tenant_id = ?
               AND definition_id = ?
               AND status = 'ACTIVE'
               AND (expires_at IS NULL OR expires_at > now())
               AND permission_type IN (%s)
            """;

    private final JdbcTemplate jdbc;

    public SharePermissionReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<SharePermissionView> findDetail(SharePermissionId id) {
        return jdbc.query(SELECT_ONE, MAPPER, id.value()).stream().findFirst();
    }

    @Override
    public PageView<SharePermissionView> search(ListSharePermissionsQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.ownerTenantId() != null) { w.append(" AND owner_tenant_id = ?"); args.add(q.ownerTenantId()); }
        if (q.granteeTenantId() != null) { w.append(" AND grantee_tenant_id = ?"); args.add(q.granteeTenantId()); }
        if (q.definitionId() != null) { w.append(" AND definition_id = ?"); args.add(q.definitionId()); }
        if (q.permissionType() != null) { w.append(" AND permission_type = ?"); args.add(q.permissionType().name()); }
        if (q.status() != null) { w.append(" AND status = ?"); args.add(q.status().name()); }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + w, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_BASE + w + " ORDER BY granted_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<SharePermissionView> items = jdbc.query(pageSql, MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    @Override
    public boolean hasPermission(CheckPermissionQuery q) {
        Objects.requireNonNull(q, "query");
        String inClause = q.requiredType() == PermissionType.VIEW
                ? "'VIEW','EXECUTE'"
                : "'EXECUTE'";
        Long count = jdbc.queryForObject(
                String.format(CHECK_PERMISSION, inClause), Long.class,
                q.granteeTenantId(), q.definitionId());
        return count != null && count > 0;
    }

    /**
     * US-15: effective status tính LAZY — nếu ACTIVE và expires_at <= now() → EXPIRED (view-only).
     */
    private static final RowMapper<SharePermissionView> MAPPER = (rs, i) -> {
        Timestamp revokedAt = rs.getTimestamp("revoked_at");
        Timestamp expiresAtTs = rs.getTimestamp("expires_at");
        Instant expiresAt = expiresAtTs == null ? null : expiresAtTs.toInstant();

        PermissionStatus dbStatus = PermissionStatus.valueOf(rs.getString("status"));
        PermissionStatus effective = dbStatus;
        if (dbStatus == PermissionStatus.ACTIVE
                && expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            effective = PermissionStatus.EXPIRED;
        }

        return new SharePermissionView(
                rs.getObject("id", UUID.class),
                rs.getObject("owner_tenant_id", UUID.class),
                rs.getObject("grantee_tenant_id", UUID.class),
                rs.getObject("definition_id", UUID.class),
                PermissionType.valueOf(rs.getString("permission_type")),
                effective,
                rs.getTimestamp("granted_at").toInstant(),
                revokedAt == null ? null : revokedAt.toInstant(),
                expiresAt
        );
    };
}
