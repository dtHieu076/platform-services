package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.event.TemplateMetadataUpdatedEvent;
import com.reportplatform.core.template.domain.event.TemplateStatusChangedEvent;
import com.reportplatform.core.template.domain.event.TemplateUploadedEvent;
import com.reportplatform.core.template.domain.event.TemplateVersionPublishedEvent;
import com.reportplatform.core.template.domain.exception.EmptyOutputFormatsException;
import com.reportplatform.core.template.domain.exception.InvalidTemplateStatusTransitionException;
import com.reportplatform.core.template.domain.exception.TemplateVersionNotFoundException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Aggregate Root — ReportTemplate (versioned + lifecycle status + test-render flag).
 */
public final class ReportTemplate extends AggregateRoot {
    private final TemplateId id;
    private final TenantId tenantId;
    private final TemplateCode templateCode;
    private String name;
    private String description;
    private TemplateStatus status;
    private Set<OutputFormat> outputFormats;
    private final List<TemplateVersion> versions;

    private ReportTemplate(TemplateId id, TenantId tenantId, TemplateCode templateCode, String name,
                           String description, TemplateStatus status, Set<OutputFormat> outputFormats,
                           List<TemplateVersion> versions) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.templateCode = Objects.requireNonNull(templateCode, "templateCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.status = Objects.requireNonNull(status, "status");
        this.outputFormats = copyAndValidateFormats(outputFormats);
        this.versions = new ArrayList<>(Objects.requireNonNull(versions, "versions"));
    }

    public static ReportTemplate create(TemplateId id, TenantId tenantId, TemplateCode code, String name,
                                        String description, Set<OutputFormat> outputFormats,
                                        TemplateVersion firstVersion) {
        Objects.requireNonNull(firstVersion, "firstVersion");
        if (firstVersion.versionNumber().value() != 1) {
            throw new IllegalArgumentException("First version must be v1");
        }
        List<TemplateVersion> vs = new ArrayList<>();
        vs.add(firstVersion);
        ReportTemplate t = new ReportTemplate(id, tenantId, code, name, description,
                TemplateStatus.ACTIVE, outputFormats, vs);
        t.registerEvent(TemplateUploadedEvent.of(id, tenantId, code, firstVersion.checksum()));
        return t;
    }

    public static ReportTemplate reconstitute(TemplateId id, TenantId tenantId, TemplateCode code,
                                              String name, String description, TemplateStatus status,
                                              Set<OutputFormat> outputFormats,
                                              List<TemplateVersion> versions) {
        return new ReportTemplate(id, tenantId, code, name, description, status, outputFormats, versions);
    }

    // ---- Version behavior --------------------------------------------------
    public TemplateVersionNumber nextVersionNumber() {
        int max = versions.stream().mapToInt(v -> v.versionNumber().value()).max().orElse(0);
        return TemplateVersionNumber.of(max + 1);
    }

    public TemplateVersion addDraftVersion(TemplateVersion version) {
        Objects.requireNonNull(version, "version");
        int expected = nextVersionNumber().value();
        if (version.versionNumber().value() != expected) {
            throw new IllegalArgumentException(
                    "Version number mismatch: expected " + expected + ", got " + version.versionNumber().value());
        }
        versions.add(version);
        registerEvent(TemplateUploadedEvent.of(this.id, this.tenantId, this.templateCode, version.checksum()));
        return version;
    }

    public void publishVersion(TemplateVersionId versionId, TemplateComplexity complexity, int subReportCount) {
        Objects.requireNonNull(versionId, "versionId");
        Objects.requireNonNull(complexity, "complexity");
        TemplateVersion target = findVersion(versionId)
                .orElseThrow(() -> new TemplateVersionNotFoundException(this.id, versionId));
        for (TemplateVersion v : versions) {
            if (!v.id().equals(target.id()) && v.status() == TemplateVersionStatus.PUBLISHED) {
                v.changeStatus(TemplateVersionStatus.ARCHIVED);
            }
        }
        target.assignPublishMetadata(complexity, subReportCount);
        target.changeStatus(TemplateVersionStatus.PUBLISHED);
        registerEvent(TemplateVersionPublishedEvent.of(
                this.id, this.tenantId, target.id(), target.versionNumber(), complexity, subReportCount));
    }

    /** US-008: đánh dấu 1 version đã test render thành công (không emit event audit). */
    public void markVersionTestRendered(TemplateVersionId versionId, Instant at) {
        TemplateVersion target = findVersion(versionId)
                .orElseThrow(() -> new TemplateVersionNotFoundException(this.id, versionId));
        target.markTestRendered(at);
    }

    public boolean hasVersionWithChecksum(JrxmlChecksum checksum) {
        Objects.requireNonNull(checksum, "checksum");
        return versions.stream().anyMatch(v -> v.checksum().equals(checksum));
    }

    // ---- Lifecycle (US-047) ------------------------------------------------
    public void updateMetadata(String newName, String newDescription, Set<OutputFormat> newFormats) {
        this.name = requireNonBlank(newName, "name");
        this.description = newDescription;
        this.outputFormats = copyAndValidateFormats(newFormats);
        registerEvent(TemplateMetadataUpdatedEvent.of(this.id, this.tenantId));
    }
    public void changeStatus(TemplateStatus newStatus) {
        Objects.requireNonNull(newStatus, "newStatus");
        if (this.status == newStatus) return;
        if (!this.status.canTransitionTo(newStatus)) {
            throw new InvalidTemplateStatusTransitionException(this.id, this.status, newStatus);
        }
        TemplateStatus old = this.status;
        this.status = newStatus;
        registerEvent(TemplateStatusChangedEvent.of(this.id, this.tenantId, old, newStatus));
    }
    public void deactivate() { changeStatus(TemplateStatus.INACTIVE); }
    public void reactivate() { changeStatus(TemplateStatus.ACTIVE); }
    public void archive()    { changeStatus(TemplateStatus.ARCHIVED); }

    // ---- Query helpers -----------------------------------------------------
    public Optional<TemplateVersion> latestVersion() {
        return versions.stream().max((a, b) ->
                Integer.compare(a.versionNumber().value(), b.versionNumber().value()));
    }
    public Optional<TemplateVersion> publishedVersion() {
        return versions.stream().filter(v -> v.status().isUsableForNewJobs()).findFirst();
    }
    public Optional<TemplateVersion> findVersion(TemplateVersionId versionId) {
        return versions.stream().filter(v -> v.id().equals(versionId)).findFirst();
    }
    public TemplateVersion versionForDownload() {
        return publishedVersion().or(this::latestVersion)
                .orElseThrow(() -> new IllegalStateException("Template has no version"));
    }

    // ---- Getters -----------------------------------------------------------
    public TemplateId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public TemplateCode templateCode() { return templateCode; }
    public String name() { return name; }
    public String description() { return description; }
    public TemplateStatus status() { return status; }
    public Set<OutputFormat> outputFormats() { return Collections.unmodifiableSet(outputFormats); }
    public List<TemplateVersion> versions() { return Collections.unmodifiableList(versions); }

    private static Set<OutputFormat> copyAndValidateFormats(Set<OutputFormat> formats) {
        if (formats == null || formats.isEmpty()) throw new EmptyOutputFormatsException();
        return EnumSet.copyOf(formats);
    }
    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
