package com.reportplatform.core.platformconfig.infrastructure.readmodel;

import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigReadModel;
import com.reportplatform.core.platformconfig.application.query.ListConfigsQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.application.view.PageView;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class PlatformConfigReadModelAdapter implements PlatformConfigReadModel {

    private static final String SELECT_BY_KEY = """
            SELECT id, config_key, config_value, value_type, description, updated_at
              FROM platform_config WHERE config_key = ?
            """;

    private static final String COUNT_BASE = "SELECT COUNT(*) FROM platform_config WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, config_key, config_value, value_type, description, updated_at
              FROM platform_config WHERE 1=1
            """;

    private final JdbcTemplate jdbc;
    public PlatformConfigReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<ConfigView> findByKey(ConfigKey key) {
        return jdbc.query(SELECT_BY_KEY, MAPPER, key.value()).stream().findFirst();
    }

    @Override
    public PageView<ConfigView> search(ListConfigsQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.keyPrefix() != null && !q.keyPrefix().isBlank()) {
            w.append(" AND config_key LIKE ?");
            args.add(q.keyPrefix() + "%");
        }
        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + w, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_BASE + w + " ORDER BY config_key ASC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<ConfigView> items = jdbc.query(pageSql, MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    private static final RowMapper<ConfigView> MAPPER = (rs, i) -> new ConfigView(
            rs.getObject("id", UUID.class),
            rs.getString("config_key"),
            rs.getString("config_value"),
            ConfigValueType.valueOf(rs.getString("value_type")),
            rs.getString("description"),
            rs.getTimestamp("updated_at").toInstant()
    );
}
