package com.reportplatform.core.reportdefinition.infrastructure.readmodel;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.ParameterBindingView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
public final class ReportDefinitionReadModelAdapter implements ReportDefinitionReadModel {
    private static final String SELECT_DEFINITION = """
            SELECT id, tenant_id, report_code, name, description, status, created_at, updated_at
              FROM report_definition WHERE id = ? AND tenant_id = ?
            """;
    private static final String VERSION_COLS = """
            id, version_number, template_id, template_checksum, status,
            channel_default, template_complexity, provider_id, supported_formats,
            default_format, created_at
            """;
    private static final String SELECT_VERSIONS =
            "SELECT " + VERSION_COLS + " FROM report_definition_version WHERE definition_id = ? ORDER BY version_number ASC";
    private static final String SELECT_ONE_VERSION =
            "SELECT " + VERSION_COLS + " FROM report_definition_version v "
            + "JOIN report_definition d ON d.id = v.definition_id "
            + "WHERE v.definition_id = ? AND v.id = ? AND d.tenant_id = ?";
    private static final String SELECT_BINDINGS = """
            SELECT jrxml_param_name, json_path, required, declared_type, deprecated_since_version
              FROM report_definition_parameter_binding
             WHERE version_id = ? ORDER BY order_index ASC
            """;
    private static final String COUNT_BASE = "SELECT COUNT(*) FROM report_definition WHERE 1=1 ";
    private static final String SELECT_SUMMARY_BASE = """
            SELECT rd.id, rd.tenant_id, rd.report_code, rd.name, rd.status, rd.created_at,
                   (SELECT COUNT(*) FROM report_definition_version WHERE definition_id = rd.id) AS total_versions,
                   (SELECT version_number FROM report_definition_version
                     WHERE definition_id = rd.id AND status = 'PUBLISHED' LIMIT 1) AS published_number
              FROM report_definition rd WHERE 1=1
            """;
    private final JdbcTemplate jdbc;
    public ReportDefinitionReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }
    @Override
    public Optional<ReportDefinitionView> findDetail(TenantId tenantId, ReportDefinitionId id) {
        List<ReportDefinitionView> shells = jdbc.query(SELECT_DEFINITION, DETAIL_MAPPER, id.value(), tenantId.value());
        if (shells.isEmpty()) return Optional.empty();
        ReportDefinitionView shell = shells.get(0);
        List<VersionView> versionShells = jdbc.query(SELECT_VERSIONS, VERSION_MAPPER, id.value());
        List<VersionView> versions = new ArrayList<>(versionShells.size());
        for (VersionView vs : versionShells) {
            List<ParameterBindingView> bindings = jdbc.query(SELECT_BINDINGS, BINDING_MAPPER, vs.id());
            versions.add(withBindings(vs, bindings));
        }
        return Optional.of(new ReportDefinitionView(
                shell.id(), shell.tenantId(), shell.reportCode(), shell.name(), shell.description(),
                shell.status(), versions, shell.createdAt(), shell.updatedAt()
        ));
    }
    @Override
    public Optional<VersionView> findVersion(TenantId tenantId, ReportDefinitionId defId, ReportDefinitionVersionId versionId) {
        List<VersionView> res = jdbc.query(SELECT_ONE_VERSION, VERSION_MAPPER, defId.value(), versionId.value(), tenantId.value());
        if (res.isEmpty()) return Optional.empty();
        VersionView vs = res.get(0);
        List<ParameterBindingView> bindings = jdbc.query(SELECT_BINDINGS, BINDING_MAPPER, versionId.value());
        return Optional.of(withBindings(vs, bindings));
    }
    @Override
    public Optional<ReportDefinitionView> findDetail(ReportDefinitionId id) {
        List<ReportDefinitionView> shells = jdbc.query(
                "SELECT id, tenant_id, report_code, name, description, status, created_at, updated_at FROM report_definition WHERE id = ?",
                DETAIL_MAPPER, id.value());
        if (shells.isEmpty()) return Optional.empty();
        ReportDefinitionView shell = shells.get(0);
        List<VersionView> versions = loadVersions(id);
        return Optional.of(new ReportDefinitionView(shell.id(), shell.tenantId(), shell.reportCode(),
                shell.name(), shell.description(), shell.status(), versions,
                shell.createdAt(), shell.updatedAt()));
    }

    @Override
    public Optional<VersionView> findVersion(ReportDefinitionId defId,
                                             ReportDefinitionVersionId versionId) {
        List<VersionView> res = jdbc.query(
                "SELECT " + VERSION_COLS + " FROM report_definition_version WHERE definition_id = ? AND id = ?",
                VERSION_MAPPER, defId.value(), versionId.value());
        if (res.isEmpty()) return Optional.empty();
        VersionView vs = res.get(0);
        List<ParameterBindingView> bindings = jdbc.query(SELECT_BINDINGS, BINDING_MAPPER, versionId.value());
        return Optional.of(withBindings(vs, bindings));
    }

    private List<VersionView> loadVersions(ReportDefinitionId id) {
        List<VersionView> versionShells = jdbc.query(SELECT_VERSIONS, VERSION_MAPPER, id.value());
        List<VersionView> versions = new ArrayList<>(versionShells.size());
        for (VersionView vs : versionShells) {
            List<ParameterBindingView> bindings = jdbc.query(SELECT_BINDINGS, BINDING_MAPPER, vs.id());
            versions.add(withBindings(vs, bindings));
        }
        return versions;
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
        if (q.reportCode() != null && !q.reportCode().isBlank()) {
            w.append(" AND LOWER(rd.report_code) = ?");
            args.add(q.reportCode().toLowerCase());
        }
        if (q.status() != null) { w.append(" AND rd.status = ?"); args.add(q.status().name()); }
        StringBuilder countWhere = new StringBuilder(w.toString().replace("rd.", ""));
        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + countWhere, Long.class, args.toArray())
        ).orElse(0L);
        String pageSql = SELECT_SUMMARY_BASE + w + " ORDER BY rd.created_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<ReportDefinitionSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }
    private static VersionView withBindings(VersionView vs, List<ParameterBindingView> bindings) {
        return new VersionView(
                vs.id(), vs.versionNumber(), vs.templateId(), vs.templateChecksum(),
                vs.status(), vs.channelDefault(), vs.templateComplexity(),
                bindings, vs.providerId(), vs.supportedFormats(), vs.defaultFormat(), vs.createdAt());
    }
    private static Set<OutputFormat> parseFormats(String csv) {
        if (csv == null || csv.isBlank()) return EnumSet.noneOf(OutputFormat.class);
        return Arrays.stream(csv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty())
                .map(OutputFormat::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(OutputFormat.class)));
    }
    private static final RowMapper<ReportDefinitionView> DETAIL_MAPPER = (rs, i) -> new ReportDefinitionView(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getString("report_code"),
            rs.getString("name"),
            rs.getString("description"),
            DefinitionStatus.valueOf(rs.getString("status")),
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
            rs.getObject("provider_id", UUID.class),
            parseFormats(rs.getString("supported_formats")),
            OutputFormat.valueOf(rs.getString("default_format")),
            rs.getTimestamp("created_at").toInstant()
    );
    private static final RowMapper<ParameterBindingView> BINDING_MAPPER = (rs, i) -> {
        int since = rs.getInt("deprecated_since_version");
        Integer deprecatedSince = rs.wasNull() ? null : since;
        return new ParameterBindingView(
                rs.getString("jrxml_param_name"),
                rs.getString("json_path"),
                rs.getBoolean("required"),
                rs.getString("declared_type"),
                deprecatedSince
        );
    };
    private static final RowMapper<ReportDefinitionSummaryView> SUMMARY_MAPPER = (rs, i) -> {
        int totalVersions = rs.getInt("total_versions");
        int publishedNumber = rs.getInt("published_number");
        Integer published = rs.wasNull() ? null : publishedNumber;
        return new ReportDefinitionSummaryView(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("report_code"),
                rs.getString("name"),
                DefinitionStatus.valueOf(rs.getString("status")),
                totalVersions,
                published,
                rs.getTimestamp("created_at").toInstant()
        );
    };
}
