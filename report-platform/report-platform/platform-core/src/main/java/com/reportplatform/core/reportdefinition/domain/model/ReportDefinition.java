package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionCreatedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionVersionCreatedEvent;
import com.reportplatform.core.reportdefinition.domain.event.ReportDefinitionVersionPublishedEvent;
import com.reportplatform.core.reportdefinition.domain.exception.NoDraftVersionException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Aggregate Root — ReportDefinition.
 *
 * <p>Chứa 1 collection {@link ReportDefinitionVersion}. Invariant:
 * <ul>
 *   <li>Có tối thiểu 1 version (khi create truyền vào version đầu tiên).</li>
 *   <li>Chỉ 1 version DRAFT tại 1 thời điểm — publish sẽ auto ARCHIVE version PUBLISHED cũ.</li>
 *   <li>versionNumber monotonic, tăng từ 1.</li>
 * </ul>
 *
 * <p>Cross-context safety:
 * <ul>
 *   <li>Không import class từ {@code template.*}. Chỉ giữ {@code templateId (UUID)} và
 *       {@code templateChecksum (String)} — snapshot khi tạo version.</li>
 *   <li>Không import class từ {@code tenant.*}. Chỉ giữ {@link TenantId} qua shared kernel.</li>
 * </ul>
 */
public final class ReportDefinition extends AggregateRoot {

    private final ReportDefinitionId id;
    private final TenantId tenantId;
    private final ReportCode reportCode;
    private String name;
    private String description;
    private final List<ReportDefinitionVersion> versions;

    private ReportDefinition(ReportDefinitionId id, TenantId tenantId, ReportCode reportCode,
                             String name, String description, List<ReportDefinitionVersion> versions) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.reportCode = Objects.requireNonNull(reportCode, "reportCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.versions = new ArrayList<>(Objects.requireNonNull(versions, "versions"));
        if (this.versions.isEmpty()) {
            throw new IllegalArgumentException("ReportDefinition must have at least 1 version");
        }
    }

    /**
     * Tạo definition mới với version 1 (DRAFT).
     * Emit {@link ReportDefinitionCreatedEvent} + {@link ReportDefinitionVersionCreatedEvent}.
     */
    public static ReportDefinition create(TenantId tenantId, ReportCode reportCode, String name,
                                          String description, UUID templateId, String templateChecksum,
                                          ChannelDefault channelDefault, TemplateComplexity complexity,
                                          List<ParameterBinding> bindings) {
        ReportDefinitionVersion v1 = ReportDefinitionVersion.createDraft(
                VersionNumber.first(), templateId, templateChecksum,
                channelDefault, complexity, bindings);

        ReportDefinition def = new ReportDefinition(
                ReportDefinitionId.newId(), tenantId, reportCode, name, description,
                new ArrayList<>(List.of(v1))
        );
        def.registerEvent(ReportDefinitionCreatedEvent.of(def.id, tenantId, reportCode));
        def.registerEvent(ReportDefinitionVersionCreatedEvent.of(
                def.id, tenantId, v1.id(), v1.versionNumber()));
        return def;
    }

    public static ReportDefinition reconstitute(ReportDefinitionId id, TenantId tenantId,
                                                ReportCode reportCode, String name, String description,
                                                List<ReportDefinitionVersion> versions) {
        return new ReportDefinition(id, tenantId, reportCode, name, description, versions);
    }

    // ---- Behavior ----------------------------------------------------------

    public void rename(String newName, String newDescription) {
        this.name = requireNonBlank(newName, "name");
        this.description = newDescription;
    }

    /**
     * Tạo version mới (DRAFT). VersionNumber = max(current) + 1.
     * Nếu đang có 1 version DRAFT khác → vẫn cho tạo (nhiều DRAFT là được, nhưng
     * publish 1 draft khác sẽ archive không đúng — bởi vậy ta enforce ở publish flow).
     * Tuy nhiên để đơn giản, chấp nhận multi-draft — publish sẽ chỉ đóng version cũ nhất PUBLISHED.
     */
    public ReportDefinitionVersion addVersion(UUID templateId, String templateChecksum,
                                              ChannelDefault channelDefault,
                                              TemplateComplexity complexity,
                                              List<ParameterBinding> bindings) {
        int maxVersion = versions.stream()
                .mapToInt(v -> v.versionNumber().value())
                .max().orElse(0);
        VersionNumber next = VersionNumber.of(maxVersion + 1);
        ReportDefinitionVersion newVersion = ReportDefinitionVersion.createDraft(
                next, templateId, templateChecksum, channelDefault, complexity, bindings);
        versions.add(newVersion);
        registerEvent(ReportDefinitionVersionCreatedEvent.of(
                this.id, this.tenantId, newVersion.id(), newVersion.versionNumber()));
        return newVersion;
    }

    /**
     * Publish 1 version DRAFT. Auto-archive các version PUBLISHED khác cùng definition.
     * Emit {@link ReportDefinitionVersionPublishedEvent}.
     */
    public void publishVersion(ReportDefinitionVersionId versionId) {
        ReportDefinitionVersion target = findVersion(versionId);
        if (target.status() != VersionStatus.DRAFT) {
            // Nếu đã PUBLISHED thì idempotent; nếu ARCHIVED thì fail qua transition.
            target.changeStatus(VersionStatus.PUBLISHED);
        } else {
            // Auto archive các version PUBLISHED khác trước.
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

    public void archiveVersion(ReportDefinitionVersionId versionId) {
        findVersion(versionId).changeStatus(VersionStatus.ARCHIVED);
    }

    // ---- Draft mutation (chỉ trên DRAFT version) ---------------------------

    public void updateDraftBindings(ReportDefinitionVersionId versionId, List<ParameterBinding> bindings) {
        findVersion(versionId).updateBindings(bindings);
    }

    public void updateDraftChannelDefault(ReportDefinitionVersionId versionId, ChannelDefault ch) {
        findVersion(versionId).updateChannelDefault(ch);
    }

    public void updateDraftComplexity(ReportDefinitionVersionId versionId, TemplateComplexity tc) {
        findVersion(versionId).updateTemplateComplexity(tc);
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

    /** Ném lỗi nếu không có DRAFT nào (dùng khi API "publish draft mới nhất"). */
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
    public List<ReportDefinitionVersion> versions() {
        return Collections.unmodifiableList(versions);
    }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
