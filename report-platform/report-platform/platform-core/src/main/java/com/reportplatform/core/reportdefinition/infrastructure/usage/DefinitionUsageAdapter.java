package com.reportplatform.core.reportdefinition.infrastructure.usage;

import com.reportplatform.core.job.application.port.out.JobUsageReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 cross-feature adapter. Gọi job.JobUsageReadModel (port công khai) — KHÔNG chọc bảng job.
 * Số Definition tham chiếu template lấy từ repo NỘI BỘ. Lỗi đọc job -> empty (S5).
 */
public final class DefinitionUsageAdapter implements DefinitionUsagePort {
    private final JobUsageReadModel jobUsage;
    private final ReportDefinitionSpringDataRepository defRepo;

    public DefinitionUsageAdapter(JobUsageReadModel jobUsage,
                                  ReportDefinitionSpringDataRepository defRepo) {
        this.jobUsage = Objects.requireNonNull(jobUsage);
        this.defRepo = Objects.requireNonNull(defRepo);
    }

    @Override
    public Optional<VersionUsage> versionUsage(UUID versionId) {
        try {
            JobUsageReadModel.VersionUsage u = jobUsage.usageByDefinitionVersion(versionId);
            return Optional.of(new VersionUsage(
                    u.totalJobs(), u.distinctConsumers(), u.pinnedConsumers(),
                    u.runningJobs(), u.lastSubmittedAt()));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<TemplateVersionJobUsage> templateVersionJobUsage(String templateChecksum) {
        try {
            JobUsageReadModel.TemplateVersionUsage u = jobUsage.usageByTemplateChecksum(templateChecksum);
            return Optional.of(new TemplateVersionJobUsage(u.totalJobs(), u.runningJobs(), u.lastSubmittedAt()));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<FieldUsage> fieldUsage(UUID versionId, String fieldName) {
        try {
            JobUsageReadModel.FieldUsage u = jobUsage.fieldUsage(versionId, fieldName);
            return Optional.of(new FieldUsage(u.usedJobs(), u.declaredJobs(), u.lastUsedAt()));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    @Override
    public long definitionsReferencingTemplate(UUID templateId) {
        return defRepo.countDefinitionsReferencingTemplate(templateId);
    }
}
