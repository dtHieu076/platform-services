package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.AnalyzeDefinitionVersionImpactCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeDefinitionVersionImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.view.DefinitionVersionImpactView;
import com.reportplatform.core.reportdefinition.application.view.ImpactVerdict;

import java.util.Objects;
import java.util.Optional;

public final class AnalyzeDefinitionVersionImpactUseCaseImpl
        implements AnalyzeDefinitionVersionImpactUseCase {

    private final DefinitionUsagePort usagePort;

    public AnalyzeDefinitionVersionImpactUseCaseImpl(DefinitionUsagePort usagePort) {
        this.usagePort = Objects.requireNonNull(usagePort);
    }

    @Override
    public DefinitionVersionImpactView execute(AnalyzeDefinitionVersionImpactCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        Optional<DefinitionUsagePort.VersionUsage> usage = usagePort.versionUsage(cmd.versionId());
        if (usage.isEmpty()) {   // S5
            return new DefinitionVersionImpactView(
                    cmd.definitionId(), cmd.versionId(), false,
                    0, 0, 0, 0, null, ImpactVerdict.UNAVAILABLE,
                    "Không thể xác nhận tác động lúc này (nguồn usage không khả dụng); khuyến nghị hoãn.");
        }
        DefinitionUsagePort.VersionUsage u = usage.get();
        long total = u.totalJobs() + u.distinctConsumers() + u.pinnedConsumers() + u.runningJobs();
        if (total == 0) {        // S4
            return new DefinitionVersionImpactView(
                    cmd.definitionId(), cmd.versionId(), true,
                    0, 0, 0, 0, null, ImpactVerdict.SAFE, "Không có tác động — an toàn để deprecate/xóa.");
        }
        return new DefinitionVersionImpactView(   // S1
                cmd.definitionId(), cmd.versionId(), true,
                u.totalJobs(), u.distinctConsumers(), u.pinnedConsumers(), u.runningJobs(),
                u.lastSubmittedAt(), ImpactVerdict.HAS_DEPENDENCY,
                "Còn phụ thuộc: " + u.pinnedConsumers() + " Consumer PIN version này, "
                        + u.distinctConsumers() + " Consumer từng dùng, "
                        + u.runningJobs() + " job đang chạy.");
    }
}
