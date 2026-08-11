package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.AnalyzeFieldImpactCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeFieldImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.view.FieldImpactView;
import com.reportplatform.core.reportdefinition.application.view.ImpactVerdict;
import com.reportplatform.core.reportdefinition.application.view.ParameterBindingView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.Objects;
import java.util.Optional;

/**
 * US-044 S2 (PA C) — field impact:
 *   - schema: field còn/không + deprecatedSinceVersion (reportdefinition nội bộ).
 *   - usage thật (report_job_field_usage) qua DefinitionUsagePort: usedJobs (resolved=true)
 *     + declaredJobs (tổng). Verdict dựa usedJobs: >0 HAS_DEPENDENCY; =0 SAFE; nguồn lỗi UNAVAILABLE.
 *   - Cam kết (b): message ghi rõ field-usage là BEST-EFFORT (có thể khuyết nếu recording từng lỗi).
 */
public final class AnalyzeFieldImpactUseCaseImpl implements AnalyzeFieldImpactUseCase {

    private static final String BEST_EFFORT =
            " (Lưu ý: field-usage là dữ liệu quan sát best-effort, có thể khuyết nếu việc ghi từng lỗi; "
            + "cân nhắc khi deprecate.)";

    private final ReportDefinitionReadModel readModel;
    private final DefinitionUsagePort usagePort;

    public AnalyzeFieldImpactUseCaseImpl(ReportDefinitionReadModel readModel,
                                         DefinitionUsagePort usagePort) {
        this.readModel = Objects.requireNonNull(readModel);
        this.usagePort = Objects.requireNonNull(usagePort);
    }

    @Override
    public FieldImpactView execute(AnalyzeFieldImpactCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId defId = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinitionVersionId verId = ReportDefinitionVersionId.of(cmd.versionId());
        VersionView version = readModel.findVersion(defId, verId)
                .orElseThrow(() -> new VersionNotFoundException(defId, verId));

        Optional<ParameterBindingView> field = version.bindings().stream()
                .filter(b -> b.jrxmlParamName().equals(cmd.fieldName()))
                .findFirst();
        boolean exists = field.isPresent();
        Integer deprecatedSince = field.map(ParameterBindingView::deprecatedSinceVersion).orElse(null);

        String schemaNote = exists
                ? (deprecatedSince != null
                    ? "Field đang deprecated từ version " + deprecatedSince + "."
                    : "Field còn hiệu lực trong schema.")
                : "Field không tồn tại trong schema của version này.";

        Optional<DefinitionUsagePort.FieldUsage> usage = usagePort.fieldUsage(cmd.versionId(), cmd.fieldName());
        if (usage.isEmpty()) {   // nguồn field-usage lỗi
            return new FieldImpactView(
                    cmd.definitionId(), cmd.versionId(), cmd.fieldName(),
                    exists, deprecatedSince, false, null, null, null,
                    ImpactVerdict.UNAVAILABLE,
                    schemaNote + " Không thể xác nhận usage field lúc này; khuyến nghị hoãn." + BEST_EFFORT);
        }

        DefinitionUsagePort.FieldUsage u = usage.get();
        ImpactVerdict verdict = u.usedJobs() > 0 ? ImpactVerdict.HAS_DEPENDENCY : ImpactVerdict.SAFE;
        String usageNote = verdict == ImpactVerdict.HAS_DEPENDENCY
                ? (" Field đang được feed data: " + u.usedJobs() + " job (khai ở " + u.declaredJobs() + " job).")
                : (" Field chưa job nào feed data (khai ở " + u.declaredJobs()
                        + " job) — an toàn cân nhắc deprecate.");

        return new FieldImpactView(
                cmd.definitionId(), cmd.versionId(), cmd.fieldName(),
                exists, deprecatedSince, true,
                u.usedJobs(), u.declaredJobs(), u.lastUsedAt(),
                verdict, schemaNote + usageNote + BEST_EFFORT);
    }
}
