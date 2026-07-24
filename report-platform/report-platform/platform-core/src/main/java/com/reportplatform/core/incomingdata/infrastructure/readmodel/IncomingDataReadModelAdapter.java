package com.reportplatform.core.incomingdata.infrastructure.readmodel;

import com.reportplatform.core.incomingdata.application.port.out.IncomingDataReadModel;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class IncomingDataReadModelAdapter implements IncomingDataReadModel {

    private static final String SELECT_METADATA = """
            SELECT id, tenant_id, provider_id, correlation_id, payload_size_bytes,
                   status, received_at, expires_at, claimed_by_job_id, claimed_at, consumed_at
              FROM incoming_data WHERE id = ?
            """;

    private final JdbcTemplate jdbc;
    public IncomingDataReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<IncomingDataView> findDetail(IncomingDataId id) {
        List<IncomingDataView> res = jdbc.query(SELECT_METADATA, MAPPER, id.value());
        return res.stream().findFirst();
    }

    private static Instant toInstant(Timestamp ts) { return ts == null ? null : ts.toInstant(); }

    private static final RowMapper<IncomingDataView> MAPPER = (rs, i) -> new IncomingDataView(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getObject("provider_id", UUID.class),
            rs.getString("correlation_id"),
            rs.getInt("payload_size_bytes"),
            IncomingDataStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("received_at").toInstant(),
            rs.getTimestamp("expires_at").toInstant(),
            rs.getObject("claimed_by_job_id", UUID.class),
            toInstant(rs.getTimestamp("claimed_at")),
            toInstant(rs.getTimestamp("consumed_at"))
    );
}
