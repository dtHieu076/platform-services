package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.DeleteVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.DeleteVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ForceDeleteReasonRequiredException;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotArchivedException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionPinnedException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;

import java.util.Objects;
import java.util.Optional;

/**
 * US-012 S8 — xóa cứng version. Trình tự:
 *   1. Load def; đọc version (readModel) để lấy status -> báo thông điệp đúng.
 *   2. A1: status != ARCHIVED -> VersionNotArchivedException (chặn PUBLISHED/DRAFT).
 *   3. Pin-guard (B-force + fail-safe PA A):
 *        usage = usagePort.versionUsage(versionId)
 *        pinned = usage.map(pinnedConsumers).orElse(-1)   // empty(-1) = nguồn lỗi (không xác nhận được)
 *        if (pinned != 0):  // pinned>0 HOẶC nguồn lỗi
 *            if (!force) -> VersionPinnedException
 *            if (reason blank) -> ForceDeleteReasonRequiredException
 *   4. def.removeVersion(versionId, force, reason)  // domain guard A1 + ≥1 version + emit event
 *   5. save + publish (audit DEFINITION_VERSION_DELETED).
 */
public final class DeleteVersionUseCaseImpl implements DeleteVersionUseCase {
    private final ReportDefinitionRepository repository;
    private final ReportDefinitionReadModel readModel;
    private final DefinitionUsagePort usagePort;
    private final ReportDefinitionEventPublisher publisher;

    public DeleteVersionUseCaseImpl(ReportDefinitionRepository repository,
                                    ReportDefinitionReadModel readModel,
                                    DefinitionUsagePort usagePort,
                                    ReportDefinitionEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository);
        this.readModel = Objects.requireNonNull(readModel);
        this.usagePort = Objects.requireNonNull(usagePort);
        this.publisher = Objects.requireNonNull(publisher);
    }

    @Override
    public void execute(DeleteVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId defId = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinitionVersionId verId = ReportDefinitionVersionId.of(cmd.versionId());

        ReportDefinition def = repository.findById(defId)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(defId));

        // A1: đọc status để thông điệp đúng (không ARCHIVED -> chặn ngay, không lẫn với pin).
        VersionView version = readModel.findVersion(defId, verId)
                .orElseThrow(() -> new VersionNotFoundException(defId, verId));
        if (version.status() != VersionStatus.ARCHIVED) {
            throw new VersionNotArchivedException(verId, version.status().name());
        }

        // Pin-guard (B-force) + fail-safe PA A (nguồn usage lỗi -> coi như "không xác nhận được").
        Optional<DefinitionUsagePort.VersionUsage> usage = usagePort.versionUsage(cmd.versionId());
        boolean usageUnavailable = usage.isEmpty();
        long pinned = usage.map(DefinitionUsagePort.VersionUsage::pinnedConsumers).orElse(0L);
        boolean blocked = usageUnavailable || pinned > 0;
        if (blocked) {
            if (!cmd.force()) {
                throw new VersionPinnedException(verId, pinned, usageUnavailable);
            }
            if (cmd.reason() == null || cmd.reason().isBlank()) {
                throw new ForceDeleteReasonRequiredException();
            }
        }

        // Domain xóa cứng (defense-in-depth: A1 + ≥1 version) + emit audit event.
        def.removeVersion(verId, cmd.force(), cmd.reason());
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
    }
}
