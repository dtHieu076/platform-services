package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionCreatedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionFieldDeprecatedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionStatusChangedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionVersionCreatedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionVersionDeletedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionVersionPublishedEvent;
import com.reportplatform.core.reportdefinition.domain.exception.CannotDeleteLastVersionException;
import com.reportplatform.core.reportdefinition.domain.exception.LastActiveVersionException;
import com.reportplatform.core.reportdefinition.domain.exception.NoDraftVersionException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotArchivedException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.service.DeprecationPolicy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Aggregate Root — ReportDefinition.
 *  US-011a/b: providerId/formats + status ACTIVE/INACTIVE.
 *  US-012 : deprecate field + cửa sổ ≥2 version + giữ ≥1 PUBLISHED (S7);
 *           S8: removeVersion (xóa cứng, chỉ ARCHIVED, giữ ≥1 version).
 */
public final class ReportDefinition extends AggregateRoot {
    private final ReportDefinitionId id;
    private final TenantId tenantId;
    private final ReportCode reportCode;
    private String name;
    private String description;
    private DefinitionStatus status;
    private final List<ReportDefinitionVersion> versions;

    private ReportDefinition(ReportDefinitionId id, TenantId tenantId, ReportCode reportCode,
                             String name, String description, DefinitionStatus status,
                             List<ReportDefinitionVersion> versions) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.reportCode = Objects.requireNonNull(reportCode, "reportCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.status = Objects.requireNonNull(status, "status");
        this.versions = new ArrayList<>(Objects.requireNonNull(versions, "versions"));
        if (this.versions.isEmpty()) {
            throw new IllegalArgumentException("ReportDefinition must have at least 1 version");
        }
    }

    public static ReportDefinition create(TenantId tenantId, ReportCode reportCode, String name,
                                          String description, UUID templateId, String templateChecksum,
                                          ChannelDefault channelDefault, TemplateComplexity complexity,
                                          List<ParameterBinding> bindings,
                                          UUID providerId, Set<OutputFormat> supportedFormats,
                                          OutputFormat defaultFormat) {
        ReportDefinitionVersion v1 = ReportDefinitionVersion.createDraft(
                VersionNumber.first(), templateId, templateChecksum,
                channelDefault, complexity, bindings, providerId, supportedFormats, defaultFormat);
        ReportDefinition def = new ReportDefinition(
                ReportDefinitionId.newId(), tenantId, reportCode, name, description,
                DefinitionStatus.ACTIVE, new ArrayList<>(List.of(v1)));
        def.registerEvent(ReportDefinitionCreatedEvent.of(def.id, tenantId, reportCode));
        def.registerEvent(ReportDefinitionVersionCreatedEvent.of(
                def.id, tenantId, v1.id(), v1.versionNumber()));
        return def;
    }

    public static ReportDefinition reconstitute(ReportDefinitionId id, TenantId tenantId,
                                                ReportCode reportCode, String name, String description,
                                                DefinitionStatus status,
                                                List<ReportDefinitionVersion> versions) {
        return new ReportDefinition(id, tenantId, reportCode, name, description, status, versions);
    }

    // ---- Behavior ----------------------------------------------------------
    public void rename(String newName, String newDescription) {
        this.name = requireNonBlank(newName, "name");
        this.description = newDescription;
    }

    public void changeStatus(DefinitionStatus newStatus) {
        Objects.requireNonNull(newStatus, "newStatus");
        if (this.status == newStatus) return;
        DefinitionStatus old = this.status;
        this.status = newStatus;
        registerEvent(ReportDefinitionStatusChangedEvent.of(this.id, this.tenantId, old, newStatus));
    }
    public void deactivate() { changeStatus(DefinitionStatus.INACTIVE); }
    public void activate()   { changeStatus(DefinitionStatus.ACTIVE); }

    public ReportDefinitionVersion addVersion(UUID templateId, String templateChecksum,
                                              ChannelDefault channelDefault,
                                              TemplateComplexity complexity,
                                              List<ParameterBinding> bindings,
                                              UUID providerId, Set<OutputFormat> supportedFormats,
                                              OutputFormat defaultFormat) {
        int maxVersion = versions.stream().mapToInt(v -> v.versionNumber().value()).max().orElse(0);
        VersionNumber next = VersionNumber.of(maxVersion + 1);
        final int maxV = maxVersion;
        ReportDefinitionVersion reference = versions.stream()
                .filter(v -> v.versionNumber().value() == maxV)
                .findFirst().orElse(null);
        List<ParameterBinding> effective = bindings;
        if (reference != null) {
            List<ParameterBinding> refBindings = reference.parameterBindings();
            effective = DeprecationPolicy.carryForwardDeprecation(bindings, refBindings);
            DeprecationPolicy.assertRemovable(effective, refBindings, next.value());
        }
        ReportDefinitionVersion newVersion = ReportDefinitionVersion.createDraft(
                next, templateId, templateChecksum, channelDefault, complexity, effective,
                providerId, supportedFormats, defaultFormat);
        versions.add(newVersion);
        registerEvent(ReportDefinitionVersionCreatedEvent.of(
                this.id, this.tenantId, newVersion.id(), newVersion.versionNumber()));
        return newVersion;
    }

    public void publishVersion(ReportDefinitionVersionId versionId) {
        ReportDefinitionVersion target = findVersion(versionId);
        if (target.status() != VersionStatus.DRAFT) {
            target.changeStatus(VersionStatus.PUBLISHED);
        } else {
            for (ReportDefinitionVersion v : versions) {
                if (!v.id().equals(target.id()) && v.status() == VersionStatus.PUBLISHED) {
                    v.changeStatus(VersionStatus.ARCHIVED);
                }
            }
            target.changeStatus(VersionStatus.PUBLISHED);
        }
        registerEvent(ReportDefinitionVersionPublishedEvent.of(
                this.id, this.tenantId, target.id(), target.versionNumber()));
    }

    /** US-012 S7: chặn archive version PUBLISHED cuối cùng. */
    public void archiveVersion(ReportDefinitionVersionId versionId) {
        ReportDefinitionVersion target = findVersion(versionId);
        if (target.status() == VersionStatus.PUBLISHED) {
            long publishedCount = versions.stream()
                    .filter(v -> v.status() == VersionStatus.PUBLISHED).count();
            if (publishedCount <= 1) {
                throw new LastActiveVersionException(this.id);
            }
        }
        target.changeStatus(VersionStatus.ARCHIVED);
    }

    /**
     * US-012 S8: XÓA CỨNG 1 version.
     * Domain guard (defense-in-depth): A1 — chỉ ARCHIVED; và giữ bất biến ≥1 version.
     * Pin-guard (Consumer đang pin) do use case kiểm TRƯỚC (cần dữ liệu usage ngoài aggregate).
     * Emit {@link ReportDefinitionVersionDeletedEvent} (audit; forced/reason set ở use case-side event nếu cần).
     */
    public void removeVersion(ReportDefinitionVersionId versionId, boolean forced, String reason) {
        ReportDefinitionVersion target = findVersion(versionId);   // VersionNotFound nếu không có
        if (target.status() != VersionStatus.ARCHIVED) {           // A1
            throw new VersionNotArchivedException(versionId, target.status().name());
        }
        if (versions.size() <= 1) {                                // giữ ≥1 version
            throw new CannotDeleteLastVersionException(this.id);
        }
        int versionNumber = target.versionNumber().value();
        versions.removeIf(v -> v.id().equals(versionId));
        registerEvent(ReportDefinitionVersionDeletedEvent.of(
                this.id, this.tenantId, versionId, versionNumber, forced, reason));
    }

    /** US-012 S3: đánh dấu 1 field deprecated trên DRAFT version. */
    public void deprecateField(ReportDefinitionVersionId versionId, String paramName) {
        ReportDefinitionVersion target = findVersion(versionId);
        target.deprecateBinding(paramName);
        registerEvent(ReportDefinitionFieldDeprecatedEvent.of(
                this.id, this.tenantId, versionId, paramName, target.versionNumber().value()));
    }

    // ---- Draft mutation ----------------------------------------------------
    public void updateDraftBindings(ReportDefinitionVersionId versionId, List<ParameterBinding> bindings) {
        findVersion(versionId).updateBindings(bindings);
    }
    public void updateDraftChannelDefault(ReportDefinitionVersionId versionId, ChannelDefault ch) {
        findVersion(versionId).updateChannelDefault(ch);
    }
    public void updateDraftComplexity(ReportDefinitionVersionId versionId, TemplateComplexity tc) {
        findVersion(versionId).updateTemplateComplexity(tc);
    }
    public void updateDraftProvider(ReportDefinitionVersionId versionId, UUID providerId) {
        findVersion(versionId).updateProvider(providerId);
    }
    public void updateDraftFormats(ReportDefinitionVersionId versionId,
                                   Set<OutputFormat> supportedFormats, OutputFormat defaultFormat) {
        findVersion(versionId).updateFormats(supportedFormats, defaultFormat);
    }

    // ---- Query helpers -----------------------------------------------------
    public Optional<ReportDefinitionVersion> findPublishedVersion() {
        return versions.stream().filter(v -> v.status() == VersionStatus.PUBLISHED).findFirst();
    }
    public Optional<ReportDefinitionVersion> findLatestDraft() {
        return versions.stream()
                .filter(v -> v.status() == VersionStatus.DRAFT)
                .max((a, b) -> Integer.compare(a.versionNumber().value(), b.versionNumber().value()));
    }
    public ReportDefinitionVersion requireLatestDraft() {
        return findLatestDraft().orElseThrow(() -> new NoDraftVersionException(this.id));
    }
    private ReportDefinitionVersion findVersion(ReportDefinitionVersionId versionId) {
        return versions.stream()
                .filter(v -> v.id().equals(versionId))
                .findFirst()
                .orElseThrow(() -> new VersionNotFoundException(this.id, versionId));
    }

    // ---- Getters -----------------------------------------------------------
    public ReportDefinitionId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public ReportCode reportCode() { return reportCode; }
    public String name() { return name; }
    public String description() { return description; }
    public DefinitionStatus status() { return status; }
    public List<ReportDefinitionVersion> versions() { return Collections.unmodifiableList(versions); }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
