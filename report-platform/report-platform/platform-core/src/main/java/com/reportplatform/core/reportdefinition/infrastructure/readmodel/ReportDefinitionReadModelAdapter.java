package com.reportplatform.core.reportdefinition.infrastructure.readmodel;

import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import com.reportplatform.core.reportdefinition.application.view.ParameterBindingView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ReportDefinitionReadModelAdapter implements ReportDefinitionReadModel {

    private static final String SELECT_DEFINITION = """
            SELECT id, tenant_id, report_code, name, description, created_at, updated_at
              FROM report_definition WHERE id = ?
            """;
    private static final String SELECT_VERSIONS = """
            SELECT id, version_number, template_id, template_checksum, status,
                   channel_default, template_complexity, created_at
              FROM report_definition_version WHERE definition_id = ?
              ORDER BY version_number ASC
            """;
    private static final String SELECT_ONE_VERSION = """
            SELECT id, version_number, template_id, template_checksum, status,
                   channel_default, template_complexity, created_at
              FROM report_definition_version WHERE definition_id = ? AND id = ?
            """;
    private static final String SELECT_BINDINGS = """
            SELECT jrxml_param_name, json_path, required
              FROM report_definition_parameter_binding
             WHERE version_id = ? ORDER BY order_index ASC
            """;
    private static final String COUNT_BASE = "SELECT COUNT(*) FROM report_definition WHERE 1=1 ";
    private static final String SELECT_SUMMARY_BASE = """
            SELECT rd.id, rd.tenant_id, rd.report_code, rd.name, rd.created_at,
                   (SELECT COUNT(*) FROM report_definition_version WHERE definition_id = rd.id) AS total_versions,
                   (SELECT version_number FROM report_definition_version
                     WHERE definition_id = rd.id AND status = 'PUBLISHED' LIMIT 1) AS published_number
              FROM report_definition rd WHERE 1=1
            """;

    private final JdbcTemplate jdbc;

    public ReportDefinitionReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<ReportDefinitionView> findDetail(ReportDefinitionId id) {
        List<ReportDefinitionView> shells = jdbc.query(SELECT_DEFINITION, DETAIL_MAPPER, id.value());
        if (shells.isEmpty()) return Optional.empty();
        ReportDefinitionView shell = shells.get(0);

        List<VersionView> versionShells = jdbc.query(SELECT_VERSIONS, VERSION_MAPPER, id.value());
        List<VersionView> versions = new ArrayList<>(versionShells.size());
        for (VersionView vs : versionShells) {
            List<ParameterBindingView> bindings = jdbc.query(SELECT_BINDINGS, BINDING_MAPPER, vs.id());
            versions.add(new VersionView(
                    vs.id(), vs.versionNumber(), vs.templateId(), vs.templateChecksum(),
                    vs.status(), vs.channelDefault(), vs.templateComplexity(),
                    bindings, vs.createdAt()
            ));
        }
        return Optional.of(new ReportDefinitionView(
                shell.id(), shell.tenantId(), shell.reportCode(), shell.name(), shell.description(),
                versions, shell.createdAt(), shell.updatedAt()
        ));
    }

    @Override
    public Optional<VersionView> findVersion(ReportDefinitionId defId, ReportDefinitionVersionId versionId) {
        List<VersionView> res = jdbc.query(SELECT_ONE_VERSION, VERSION_MAPPER, defId.value(), versionId.value());
        if (res.isEmpty()) return Optional.empty();
        VersionView vs = res.get(0);
        List<ParameterBindingView> bindings = jdbc.query(SELECT_BINDINGS, BINDING_MAPPER, versionId.value());
        return Optional.of(new VersionView(
                vs.id(), vs.versionNumber(), vs.templateId(), vs.templateChecksum(),
                vs.status(), vs.channelDefault(), vs.templateComplexity(),
                bindings, vs.createdAt()
        ));
    }

    @Override
    public PageView<ReportDefinitionSummaryView> search(ListReportDefinitionsQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.tenantId() != null) { w.append(" AND rd.tenant_id = ?"); args.add(q.tenantId()); }
        if (q.keyword() != null && !q.keyword().isBlank()) {
            w.append(" AND (LOWER(rd.name) LIKE ? OR LOWER(rd.report_code) LIKE ?)");
            String kw = "%" + q.keyword().toLowerCase() + "%"; args.add(kw); args.add(kw);
        }

        StringBuilder countWhere = new StringBuilder(w.toString().replace("rd.", ""));
        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + countWhere, Long.class, args.toArray())
        ).orElse(0L);

        String pageSql = SELECT_SUMMARY_BASE + w + " ORDER BY rd.created_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<ReportDefinitionSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    private static final RowMapper<ReportDefinitionView> DETAIL_MAPPER = (rs, i) -> new ReportDefinitionView(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getString("report_code"),
            rs.getString("name"),
            rs.getString("description"),
            List.of(),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    private static final RowMapper<VersionView> VERSION_MAPPER = (rs, i) -> new VersionView(
            rs.getObject("id", UUID.class),
            rs.getInt("version_number"),
            rs.getObject("template_id", UUID.class),
            rs.getString("template_checksum"),
            VersionStatus.valueOf(rs.getString("status")),
            ChannelDefault.valueOf(rs.getString("channel_default")),
            TemplateComplexity.valueOf(rs.getString("template_complexity")),
            List.of(),
            rs.getTimestamp("created_at").toInstant()
    );

    private static final RowMapper<ParameterBindingView> BINDING_MAPPER = (rs, i) -> new ParameterBindingView(
            rs.getString("jrxml_param_name"),
            rs.getString("json_path"),
            rs.getBoolean("required")
    );

    private static final RowMapper<ReportDefinitionSummaryView> SUMMARY_MAPPER = (rs, i) -> {
        int totalVersions = rs.getInt("total_versions");
        int publishedNumber = rs.getInt("published_number");
        Integer published = rs.wasNull() ? null : publishedNumber;
        return new ReportDefinitionSummaryView(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("report_code"),
                rs.getString("name"),
                totalVersions,
                published,
                rs.getTimestamp("created_at").toInstant()
        );
    };
}
