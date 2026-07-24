package com.reportplatform.core.provider.infrastructure.readmodel;

import com.reportplatform.core.provider.application.port.out.ProviderReadModel;
import com.reportplatform.core.provider.application.query.ListProvidersQuery;
import com.reportplatform.core.provider.application.view.PageView;
import com.reportplatform.core.provider.application.view.ProviderSummaryView;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.provider.domain.model.ProviderStatus;
import com.reportplatform.core.provider.domain.model.RetryBackoffStrategy;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ProviderReadModelAdapter implements ProviderReadModel {

    private static final String SELECT_DETAIL = """
            SELECT id, tenant_id, provider_code, name, description, api_key_prefix,
                   retry_strategy, retry_max_attempts, retry_initial_delay_ms, retry_max_delay_ms,
                   callback_url, status, created_at, updated_at
              FROM provider_registration WHERE id = ?
            """;

    private static final String COUNT_BASE = "SELECT COUNT(*) FROM provider_registration WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, tenant_id, provider_code, name, api_key_prefix, status, created_at
              FROM provider_registration WHERE 1=1
            """;

    private final JdbcTemplate jdbc;

    public ProviderReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<ProviderView> findDetail(ProviderId id) {
        return jdbc.query(SELECT_DETAIL, DETAIL_MAPPER, id.value()).stream().findFirst();
    }

    @Override
    public PageView<ProviderSummaryView> search(ListProvidersQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.tenantId() != null) { w.append(" AND tenant_id = ?"); args.add(q.tenantId()); }
        if (q.keyword() != null && !q.keyword().isBlank()) {
            w.append(" AND (LOWER(name) LIKE ? OR LOWER(provider_code) LIKE ?)");
            String kw = "%" + q.keyword().toLowerCase() + "%"; args.add(kw); args.add(kw);
        }
        if (q.status() != null) { w.append(" AND status = ?"); args.add(q.status().name()); }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + w, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_BASE + w + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<ProviderSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    private static final RowMapper<ProviderSummaryView> SUMMARY_MAPPER = (rs, i) -> new ProviderSummaryView(
            rs.getObject("id", java.util.UUID.class),
            rs.getObject("tenant_id", java.util.UUID.class),
            rs.getString("provider_code"),
            rs.getString("name"),
            rs.getString("api_key_prefix"),
            ProviderStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant()
    );

    private static final RowMapper<ProviderView> DETAIL_MAPPER = (rs, i) -> new ProviderView(
            rs.getObject("id", java.util.UUID.class),
            rs.getObject("tenant_id", java.util.UUID.class),
            rs.getString("provider_code"),
            rs.getString("name"),
            rs.getString("description"),
            rs.getString("api_key_prefix"),
            RetryBackoffStrategy.valueOf(rs.getString("retry_strategy")),
            rs.getInt("retry_max_attempts"),
            rs.getLong("retry_initial_delay_ms"),
            rs.getLong("retry_max_delay_ms"),
            rs.getString("callback_url"),
            ProviderStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );
}
