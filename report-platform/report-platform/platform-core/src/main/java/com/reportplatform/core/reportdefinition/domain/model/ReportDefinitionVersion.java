package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.reportdefinition.domain.exception.InvalidVersionStatusTransitionException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotMutableException;
import com.reportplatform.core.shared.domain.ValueObject;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Entity con trong aggregate {@link ReportDefinition}.
 */
public final class ReportDefinitionVersion implements ValueObject {

    private final ReportDefinitionVersionId id;
    private final VersionNumber versionNumber;
    private final UUID templateId;
    private final String templateChecksum;
    private VersionStatus status;
    private ChannelDefault channelDefault;
    private TemplateComplexity templateComplexity;
    private List<ParameterBinding> parameterBindings;
    private final Instant createdAt;

    private ReportDefinitionVersion(ReportDefinitionVersionId id, VersionNumber versionNumber,
                                    UUID templateId, String templateChecksum,
                                    VersionStatus status, ChannelDefault channelDefault,
                                    TemplateComplexity templateComplexity,
                                    List<ParameterBinding> parameterBindings,
                                    Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.versionNumber = Objects.requireNonNull(versionNumber, "versionNumber");
        this.templateId = Objects.requireNonNull(templateId, "templateId");
        this.templateChecksum = requireNonBlank(templateChecksum, "templateChecksum");
        this.status = Objects.requireNonNull(status, "status");
        this.channelDefault = Objects.requireNonNull(channelDefault, "channelDefault");
        this.templateComplexity = Objects.requireNonNull(templateComplexity, "templateComplexity");
        this.parameterBindings = List.copyOf(Objects.requireNonNull(parameterBindings, "parameterBindings"));
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Tạo version mới (DRAFT). */
    static ReportDefinitionVersion createDraft(VersionNumber versionNumber, UUID templateId,
                                               String templateChecksum, ChannelDefault channelDefault,
                                               TemplateComplexity templateComplexity,
                                               List<ParameterBinding> parameterBindings) {
        return new ReportDefinitionVersion(
                ReportDefinitionVersionId.newId(), versionNumber, templateId, templateChecksum,
                VersionStatus.DRAFT, channelDefault, templateComplexity, parameterBindings,
                Instant.now()
        );
    }

    /** Dựng lại từ persistence — dùng bởi mapper (khác package) nên phải public. */
    public static ReportDefinitionVersion reconstitute(ReportDefinitionVersionId id, VersionNumber vn,
                                                       UUID templateId, String checksum,
                                                       VersionStatus status, ChannelDefault channelDefault,
                                                       TemplateComplexity complexity,
                                                       List<ParameterBinding> bindings, Instant createdAt) {
        return new ReportDefinitionVersion(id, vn, templateId, checksum, status, channelDefault,
                complexity, bindings, createdAt);
    }

    // ---- Behavior ----------------------------------------------------------

    void changeStatus(VersionStatus newStatus) {
        if (!this.status.canTransitionTo(newStatus)) {
            throw new InvalidVersionStatusTransitionException(this.id, this.status, newStatus);
        }
        this.status = newStatus;
    }

    void updateBindings(List<ParameterBinding> newBindings) {
        assertMutable();
        this.parameterBindings = List.copyOf(Objects.requireNonNull(newBindings, "newBindings"));
    }

    void updateChannelDefault(ChannelDefault newValue) {
        assertMutable();
        this.channelDefault = Objects.requireNonNull(newValue, "channelDefault");
    }

    void updateTemplateComplexity(TemplateComplexity newValue) {
        assertMutable();
        this.templateComplexity = Objects.requireNonNull(newValue, "templateComplexity");
    }

    private void assertMutable() {
        if (!this.status.isMutable()) {
            throw new VersionNotMutableException(this.id, this.status);
        }
    }

    // ---- Getters -----------------------------------------------------------

    public ReportDefinitionVersionId id() { return id; }
    public VersionNumber versionNumber() { return versionNumber; }
    public UUID templateId() { return templateId; }
    public String templateChecksum() { return templateChecksum; }
    public VersionStatus status() { return status; }
    public ChannelDefault channelDefault() { return channelDefault; }
    public TemplateComplexity templateComplexity() { return templateComplexity; }
    public List<ParameterBinding> parameterBindings() {
        return Collections.unmodifiableList(parameterBindings);
    }
    public Instant createdAt() { return createdAt; }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}