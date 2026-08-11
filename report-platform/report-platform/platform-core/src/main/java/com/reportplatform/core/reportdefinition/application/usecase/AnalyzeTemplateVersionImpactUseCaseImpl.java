package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.AnalyzeTemplateVersionImpactCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeTemplateVersionImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateVersionLookupPort;
import com.reportplatform.core.reportdefinition.application.view.ImpactVerdict;
import com.reportplatform.core.reportdefinition.application.view.TemplateVersionImpactView;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * US-044 S3 (#3): map (templateId, versionNumber) -> checksum (TemplateVersionLookupPort)
 * -> đếm job theo template_checksum (DefinitionUsagePort). + số Definition tham chiếu template.
 */
public final class AnalyzeTemplateVersionImpactUseCaseImpl implements AnalyzeTemplateVersionImpactUseCase {

    private final TemplateVersionLookupPort templateVersionLookup;
    private final DefinitionUsagePort usagePort;

    public AnalyzeTemplateVersionImpactUseCaseImpl(TemplateVersionLookupPort templateVersionLookup,
                                                   DefinitionUsagePort usagePort) {
        this.templateVersionLookup = Objects.requireNonNull(templateVersionLookup);
        this.usagePort = Objects.requireNonNull(usagePort);
    }

    @Override
    public TemplateVersionImpactView execute(AnalyzeTemplateVersionImpactCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        Optional<TemplateVersionLookupPort.TemplateVersionRef> ref =
                templateVersionLookup.findVersion(cmd.templateId(), cmd.versionNumber());
        long defsReferencing = usagePort.definitionsReferencingTemplate(cmd.templateId());

        if (ref.isEmpty()) {   // template version không tồn tại
            return new TemplateVersionImpactView(
                    cmd.templateId(), cmd.versionNumber(), false, null,
                    defsReferencing, false, 0, 0, null,
                    defsReferencing > 0 ? ImpactVerdict.HAS_DEPENDENCY : ImpactVerdict.SAFE,
                    "Template version " + cmd.versionNumber() + " không tồn tại; "
                            + defsReferencing + " Definition tham chiếu template.");
        }

        String checksum = ref.get().checksum();
        Optional<DefinitionUsagePort.TemplateVersionJobUsage> jobUsage =
                usagePort.templateVersionJobUsage(checksum);
        boolean jobAvailable = jobUsage.isPresent();
        long totalJobs = jobAvailable ? jobUsage.get().totalJobs() : 0;
        long runningJobs = jobAvailable ? jobUsage.get().runningJobs() : 0;
        Instant lastAt = jobAvailable ? jobUsage.get().lastSubmittedAt() : null;

        ImpactVerdict verdict;
        String message;
        if (!jobAvailable && defsReferencing == 0) {   // S5
            verdict = ImpactVerdict.UNAVAILABLE;
            message = "Không thể xác nhận tác động job lúc này; số Definition tham chiếu = 0. Khuyến nghị hoãn.";
        } else if (defsReferencing == 0 && totalJobs == 0 && runningJobs == 0) {   // S4
            verdict = ImpactVerdict.SAFE;
            message = "Không có tác động — an toàn để deprecate/xóa.";
        } else {   // S3
            verdict = ImpactVerdict.HAS_DEPENDENCY;
            message = "Còn phụ thuộc: " + defsReferencing + " Definition tham chiếu, "
                    + runningJobs + " job đang chạy trên template version này"
                    + (jobAvailable ? "." : " (dữ liệu job không khả dụng, chỉ tính theo Definition).");
        }
        return new TemplateVersionImpactView(
                cmd.templateId(), cmd.versionNumber(), true, checksum,
                defsReferencing, jobAvailable, totalJobs, runningJobs, lastAt, verdict, message);
    }
}
