package com.reportplatform.core.template.infrastructure.readmodel;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.query.ListTemplatesQuery;
import com.reportplatform.core.template.application.view.PageView;
import com.reportplatform.core.template.application.view.TemplateParameterView;
import com.reportplatform.core.template.application.view.TemplateSummaryView;
import com.reportplatform.core.template.application.view.TemplateVersionView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.ParameterType;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateStatus;
import com.reportplatform.core.template.domain.model.TemplateVersionStatus;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.TemplateComplexity;
public final class TemplateReadModelAdapter implements TemplateReadModel {
    private static final String SELECT_TEMPLATE = """
            SELECT id, tenant_id, template_code, name, description, status, output_formats, created_at, updated_at
              FROM report_template WHERE id = ? AND tenant_id = ?
            """;
    private static final String SELECT_VERSIONS = """
            SELECT id, version_number, status, checksum, storage_key, complexity, sub_report_count, created_at
              FROM report_template_version
             WHERE template_id = ?
             ORDER BY version_number ASC
            """;
    private static final String SELECT_PARAMS = """
            SELECT name, type, description, required, default_value_expr
              FROM report_template_parameter
             WHERE template_version_id = ?
             ORDER BY order_index ASC
            """;
    private static final String COUNT_BASE = "SELECT COUNT(*) FROM report_template WHERE 1=1 ";
    private static final String SELECT_BASE = """
            SELECT id, tenant_id, template_code, name, status, output_formats, created_at
              FROM report_template WHERE 1=1
            """;
    private final JdbcTemplate jdbc;
    public TemplateReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override
    public Optional<TemplateView> findDetail(TenantId tenantId, TemplateId id) {
        List<TemplateView> shells = jdbc.query(SELECT_TEMPLATE, (rs, i) -> new TemplateView(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("template_code"),
                rs.getString("name"),
                rs.getString("description"),
                TemplateStatus.valueOf(rs.getString("status")),
                parseFormats(rs.getString("output_formats")),
                List.of(),   // versions điền bên dưới
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        ), id.value(), tenantId.value());
        if (shells.isEmpty()) return Optional.empty();
        TemplateView shell = shells.get(0);
        List<TemplateVersionView> versions = jdbc.query(SELECT_VERSIONS, (rs, i) -> {
            UUID versionId = rs.getObject("id", UUID.class);
            String complexity = rs.getString("complexity");
            List<TemplateParameterView> params = jdbc.query(SELECT_PARAMS, PARAM_MAPPER, versionId);
            return new TemplateVersionView(
                    versionId,
                    rs.getInt("version_number"),
                    TemplateVersionStatus.valueOf(rs.getString("status")),
                    rs.getString("checksum"),
                    rs.getString("storage_key"),
                    complexity == null ? null : TemplateComplexity.valueOf(complexity),
                    rs.getInt("sub_report_count"),
                    params,
                    rs.getTimestamp("created_at").toInstant());
        }, id.value());
        return Optional.of(new TemplateView(
                shell.id(), shell.tenantId(), shell.templateCode(), shell.name(), shell.description(),
                shell.status(), shell.outputFormats(), versions, shell.createdAt(), shell.updatedAt()));
    }
    @Override
    public Optional<TemplateView> findDetail(TemplateId id) {
        List<TemplateView> shells = jdbc.query(
                "SELECT id, tenant_id, template_code, name, description, status, output_formats, created_at, updated_at FROM report_template WHERE id = ?",
                (rs, i) -> new TemplateView(
                        rs.getObject("id", UUID.class), rs.getObject("tenant_id", UUID.class),
                        rs.getString("template_code"), rs.getString("name"), rs.getString("description"),
                        TemplateStatus.valueOf(rs.getString("status")), parseFormats(rs.getString("output_formats")),
                        List.of(), rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()),
                id.value());
        if (shells.isEmpty()) return Optional.empty();
        TemplateView shell = shells.get(0);
        List<TemplateVersionView> versions = loadVersions(id);
        return Optional.of(new TemplateView(shell.id(), shell.tenantId(), shell.templateCode(), shell.name(),
                shell.description(), shell.status(), shell.outputFormats(), versions,
                shell.createdAt(), shell.updatedAt()));
    }

    private List<TemplateVersionView> loadVersions(TemplateId id) {
        return jdbc.query(SELECT_VERSIONS, (rs, i) -> {
            UUID versionId = rs.getObject("id", UUID.class);
            String complexity = rs.getString("complexity");
            List<TemplateParameterView> params = jdbc.query(SELECT_PARAMS, PARAM_MAPPER, versionId);
            return new TemplateVersionView(versionId, rs.getInt("version_number"),
                    TemplateVersionStatus.valueOf(rs.getString("status")), rs.getString("checksum"),
                    rs.getString("storage_key"), complexity == null ? null : TemplateComplexity.valueOf(complexity),
                    rs.getInt("sub_report_count"), params, rs.getTimestamp("created_at").toInstant());
        }, id.value());
    }

    @Override
    public PageView<TemplateSummaryView> search(ListTemplatesQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        w.append(" AND tenant_id = ?"); args.add(q.tenantId());
        if (q.status() != null) { w.append(" AND status = ?"); args.add(q.status().name()); }
        if (q.templateCode() != null && !q.templateCode().isBlank()) {
            w.append(" AND LOWER(template_code) = ?");
            args.add(q.templateCode().toLowerCase());
        }
        if (q.keyword() != null && !q.keyword().isBlank()) {
            w.append(" AND (LOWER(name) LIKE ? OR LOWER(template_code) LIKE ?)");
            String kw = "%" + q.keyword().toLowerCase() + "%"; args.add(kw); args.add(kw);
        }
        if (q.outputFormat() != null) {
            w.append(" AND output_formats LIKE ?");
            args.add("%" + q.outputFormat().name() + "%");
        }
        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_BASE + w, Long.class, args.toArray())).orElse(0L);
        String pageSql = SELECT_BASE + w + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<TemplateSummaryView> items = jdbc.query(pageSql, SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }
    private static Set<OutputFormat> parseFormats(String csv) {
        if (csv == null || csv.isBlank()) return EnumSet.noneOf(OutputFormat.class);
        return Arrays.stream(csv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty())
                .map(OutputFormat::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(OutputFormat.class)));
    }
    private static final RowMapper<TemplateSummaryView> SUMMARY_MAPPER = (rs, i) -> new TemplateSummaryView(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getString("template_code"),
            rs.getString("name"),
            TemplateStatus.valueOf(rs.getString("status")),
            parseFormats(rs.getString("output_formats")),
            rs.getTimestamp("created_at").toInstant());
    private static final RowMapper<TemplateParameterView> PARAM_MAPPER = (rs, i) -> new TemplateParameterView(
            rs.getString("name"),
            ParameterType.valueOf(rs.getString("type")),
            rs.getString("description"),
            rs.getBoolean("required"),
            rs.getString("default_value_expr"));
}
