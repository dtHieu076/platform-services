package com.reportplatform.core.consumer.infrastructure.readmodel;

import com.reportplatform.core.consumer.application.port.out.ConsumerReadModel;
import com.reportplatform.core.consumer.application.query.ListConsumersQuery;
import com.reportplatform.core.consumer.application.view.ConsumerSummaryView;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.application.view.PageView;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.consumer.domain.model.ConsumerStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ConsumerReadModelAdapter implements ConsumerReadModel {

    private static final String SELECT_DETAIL = """
            SELECT id, tenant_id, consumer_code, name, description, api_key_prefix,
                   webhook_url, webhook_secret_hash, status, created_at, updated_at
              FROM consumer_registration WHERE id = ?
            """;

    private static final String COUNT_BASE = "SELECT COUNT(*) FROM consumer_registration WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, tenant_id, consumer_code, name, api_key_prefix, status, created_at
              FROM consumer_registration WHERE 1=1
            """;

    private final JdbcTemplate jdbc;

    public ConsumerReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<ConsumerView> findDetail(ConsumerId id) {
        return jdbc.query(SELECT_DETAIL, DETAIL_MAPPER, id.value()).stream().findFirst();
    }

    @Override
    public PageView<ConsumerSummaryView> search(ListConsumersQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.tenantId() != null) { w.append(" AND tenant_id = ?"); args.add(q.tenantId()); }
        if (q.keyword() != null && !q.keyword().isBlank()) {
            w.append(" AND (LOWER(name) LIKE ? OR LOWER(consumer_code) LIKE ?)");
            String kw = "%" + q.keyword().toLowerCase() + "%"; args.add(kw); args.add(kw);
        }
        if (q.status() != null) { w.append(" AND status = ?"); args.add(q.status().name()); }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + w, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_BASE + w + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<ConsumerSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    private static final RowMapper<ConsumerSummaryView> SUMMARY_MAPPER = (rs, i) -> new ConsumerSummaryView(
            rs.getObject("id", java.util.UUID.class),
            rs.getObject("tenant_id", java.util.UUID.class),
            rs.getString("consumer_code"),
            rs.getString("name"),
            rs.getString("api_key_prefix"),
            ConsumerStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant()
    );

    private static final RowMapper<ConsumerView> DETAIL_MAPPER = (rs, i) -> new ConsumerView(
            rs.getObject("id", java.util.UUID.class),
            rs.getObject("tenant_id", java.util.UUID.class),
            rs.getString("consumer_code"),
            rs.getString("name"),
            rs.getString("description"),
            rs.getString("api_key_prefix"),
            rs.getString("webhook_url"),
            rs.getString("webhook_secret_hash") != null,
            ConsumerStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );
}
