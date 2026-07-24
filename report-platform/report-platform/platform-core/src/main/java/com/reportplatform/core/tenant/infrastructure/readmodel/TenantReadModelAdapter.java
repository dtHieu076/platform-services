package com.reportplatform.core.tenant.infrastructure.readmodel;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantReadModel;
import com.reportplatform.core.tenant.application.query.SearchTenantsQuery;
import com.reportplatform.core.tenant.application.view.PageView;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.application.view.TenantSummaryView;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * §9.2 — READ side: JdbcTemplate + SQL tay, KHÔNG dùng JPA.
 * Trả về View DTO — CẤM trả aggregate.
 */
public final class TenantReadModelAdapter implements TenantReadModel {

    private static final String SELECT_DETAIL_BY_ID = """
            SELECT id, tenant_code, name, description, status,
                   request_rate_limit_per_min, max_concurrent_jobs, max_jobs_per_day,
                   s3_bucket, created_at, updated_at
              FROM tenant
             WHERE id = ?
            """;

    private static final String COUNT_BASE = "SELECT COUNT(*) FROM tenant WHERE 1=1 ";
    private static final String SELECT_SUMMARY_BASE = """
            SELECT id, tenant_code, name, status, created_at
              FROM tenant
             WHERE 1=1
            """;

    private final JdbcTemplate jdbc;

    public TenantReadModelAdapter(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<TenantDetailView> findDetail(TenantId id) {
        List<TenantDetailView> result = jdbc.query(SELECT_DETAIL_BY_ID, DETAIL_MAPPER, id.value());
        return result.stream().findFirst();
    }

    @Override
    public PageView<TenantSummaryView> search(SearchTenantsQuery query) {
        StringBuilder where = new StringBuilder();
        List<Object> args = new ArrayList<>();

        if (query.keyword() != null && !query.keyword().isBlank()) {
            where.append(" AND (LOWER(name) LIKE ? OR LOWER(tenant_code) LIKE ?)");
            String kw = "%" + query.keyword().toLowerCase() + "%";
            args.add(kw);
            args.add(kw);
        }
        if (query.status() != null) {
            where.append(" AND status = ?");
            args.add(query.status().name());
        }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + where, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_SUMMARY_BASE + where + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
        args.add(query.pageSize());
        args.add((long) query.page() * query.pageSize());

        List<TenantSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, query.page(), query.pageSize(), total);
    }

    private static final RowMapper<TenantSummaryView> SUMMARY_MAPPER = (rs, i) -> new TenantSummaryView(
            rs.getObject("id", java.util.UUID.class),
            rs.getString("tenant_code"),
            rs.getString("name"),
            TenantStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant()
    );

    private static final RowMapper<TenantDetailView> DETAIL_MAPPER = (rs, i) -> new TenantDetailView(
            rs.getObject("id", java.util.UUID.class),
            rs.getString("tenant_code"),
            rs.getString("name"),
            rs.getString("description"),
            TenantStatus.valueOf(rs.getString("status")),
            rs.getInt("request_rate_limit_per_min"),
            rs.getInt("max_concurrent_jobs"),
            rs.getInt("max_jobs_per_day"),
            rs.getString("s3_bucket"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );
}
