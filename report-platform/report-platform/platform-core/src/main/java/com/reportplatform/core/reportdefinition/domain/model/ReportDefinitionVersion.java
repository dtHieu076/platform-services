package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;
import com.reportplatform.core.reportdefinition.domain.exception.BindingNotFoundException;
import com.reportplatform.core.reportdefinition.domain.exception.DefaultFormatNotSupportedException;
import com.reportplatform.core.reportdefinition.domain.exception.EmptySupportedFormatsException;
import com.reportplatform.core.reportdefinition.domain.exception.InvalidVersionStatusTransitionException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotMutableException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entity con trong aggregate {@link ReportDefinition}.
 *  US-011: providerId + supportedFormats + defaultFormat.
 *  US-012: binding có deprecatedSinceVersion + hành vi deprecateBinding.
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
    private UUID providerId;                    // nullable
    private Set<OutputFormat> supportedFormats;
    private OutputFormat defaultFormat;
    private final Instant createdAt;

    private ReportDefinitionVersion(ReportDefinitionVersionId id, VersionNumber versionNumber,
                                    UUID templateId, String templateChecksum,
                                    VersionStatus status, ChannelDefault channelDefault,
                                    TemplateComplexity templateComplexity,
                                    List<ParameterBinding> parameterBindings,
                                    UUID providerId, Set<OutputFormat> supportedFormats,
                                    OutputFormat defaultFormat, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.versionNumber = Objects.requireNonNull(versionNumber, "versionNumber");
        this.templateId = Objects.requireNonNull(templateId, "templateId");
        this.templateChecksum = requireNonBlank(templateChecksum, "templateChecksum");
        this.status = Objects.requireNonNull(status, "status");
        this.channelDefault = Objects.requireNonNull(channelDefault, "channelDefault");
        this.templateComplexity = Objects.requireNonNull(templateComplexity, "templateComplexity");
        this.parameterBindings = List.copyOf(Objects.requireNonNull(parameterBindings, "parameterBindings"));
        this.providerId = providerId;
        this.supportedFormats = requireValidFormats(supportedFormats, defaultFormat);
        this.defaultFormat = defaultFormat;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    static ReportDefinitionVersion createDraft(VersionNumber versionNumber, UUID templateId,
                                               String templateChecksum, ChannelDefault channelDefault,
                                               TemplateComplexity templateComplexity,
                                               List<ParameterBinding> parameterBindings,
                                               UUID providerId, Set<OutputFormat> supportedFormats,
                                               OutputFormat defaultFormat) {
        return new ReportDefinitionVersion(
                ReportDefinitionVersionId.newId(), versionNumber, templateId, templateChecksum,
                VersionStatus.DRAFT, channelDefault, templateComplexity, parameterBindings,
                providerId, supportedFormats, defaultFormat, Instant.now());
    }

    public static ReportDefinitionVersion reconstitute(ReportDefinitionVersionId id, VersionNumber vn,
                                                       UUID templateId, String checksum,
                                                       VersionStatus status, ChannelDefault channelDefault,
                                                       TemplateComplexity complexity,
                                                       List<ParameterBinding> bindings,
                                                       UUID providerId, Set<OutputFormat> supportedFormats,
                                                       OutputFormat defaultFormat, Instant createdAt) {
        return new ReportDefinitionVersion(id, vn, templateId, checksum, status, channelDefault,
                complexity, bindings, providerId, supportedFormats, defaultFormat, createdAt);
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
    void updateProvider(UUID newProviderId) {
        assertMutable();
        this.providerId = newProviderId;
    }
    void updateFormats(Set<OutputFormat> newSupported, OutputFormat newDefault) {
        assertMutable();
        this.supportedFormats = requireValidFormats(newSupported, newDefault);
        this.defaultFormat = newDefault;
    }

    /**
     * US-012 S3: đánh dấu 1 field deprecated tại version number của chính version này.
     * Chỉ trên DRAFT (assertMutable). Idempotent (đã deprecated -> giữ mốc gốc).
     */
    void deprecateBinding(String paramName) {
        assertMutable();
        Objects.requireNonNull(paramName, "paramName");
        List<ParameterBinding> updated = new ArrayList<>(parameterBindings.size());
        boolean found = false;
        for (ParameterBinding b : parameterBindings) {
            if (b.jrxmlParamName().equals(paramName)) {
                found = true;
                updated.add(b.withDeprecatedSince(this.versionNumber.value()));
            } else {
                updated.add(b);
            }
        }
        if (!found) throw new BindingNotFoundException(paramName);
        this.parameterBindings = List.copyOf(updated);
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
    public List<ParameterBinding> parameterBindings() { return Collections.unmodifiableList(parameterBindings); }
    public UUID providerId() { return providerId; }
    public Set<OutputFormat> supportedFormats() { return Collections.unmodifiableSet(supportedFormats); }
    public OutputFormat defaultFormat() { return defaultFormat; }
    public Instant createdAt() { return createdAt; }

    // ---- Helpers -----------------------------------------------------------
    private static Set<OutputFormat> requireValidFormats(Set<OutputFormat> supported, OutputFormat def) {
        if (supported == null || supported.isEmpty()) {
            throw new EmptySupportedFormatsException();
        }
        Objects.requireNonNull(def, "defaultFormat");
        Set<OutputFormat> copy = EnumSet.copyOf(supported);
        if (!copy.contains(def)) {
            throw new DefaultFormatNotSupportedException(def.name(), copy.toString());
        }
        return copy;
    }
    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
