package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Entity con trong aggregate {@link ReportTemplate}. Nội dung version bất biến
 * (checksum + storageKey + parameters). complexity/subReportCount gán khi publish (US-009).
 * lastTestRenderAt: mốc test render thành công gần nhất (US-008) — cơ sở cho US-009 S2/S6.
 */
public final class TemplateVersion implements ValueObject {
    private final TemplateVersionId id;
    private final TemplateVersionNumber versionNumber;
    private TemplateVersionStatus status;
    private final JrxmlChecksum checksum;
    private final StorageObjectKey storageKey;
    private final List<TemplateParameter> parameters;
    private TemplateComplexity complexity;
    private int subReportCount;
    private Instant lastTestRenderAt;   // nullable — null = chưa từng test render OK
    private final Instant createdAt;

    private TemplateVersion(TemplateVersionId id, TemplateVersionNumber versionNumber,
                            TemplateVersionStatus status, JrxmlChecksum checksum,
                            StorageObjectKey storageKey, List<TemplateParameter> parameters,
                            TemplateComplexity complexity, int subReportCount,
                            Instant lastTestRenderAt, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.versionNumber = Objects.requireNonNull(versionNumber, "versionNumber");
        this.status = Objects.requireNonNull(status, "status");
        this.checksum = Objects.requireNonNull(checksum, "checksum");
        this.storageKey = Objects.requireNonNull(storageKey, "storageKey");
        this.parameters = copyAndValidate(parameters);
        this.complexity = complexity;
        if (subReportCount < 0) throw new IllegalArgumentException("subReportCount must be >= 0");
        this.subReportCount = subReportCount;
        this.lastTestRenderAt = lastTestRenderAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Tạo version mới DRAFT (US-007). lastTestRenderAt = null. */
    public static TemplateVersion createDraft(TemplateVersionNumber number, JrxmlChecksum checksum,
                                              StorageObjectKey storageKey,
                                              List<TemplateParameter> parameters) {
        return new TemplateVersion(TemplateVersionId.newId(), number, TemplateVersionStatus.DRAFT,
                checksum, storageKey, parameters, null, 0, null, Instant.now());
    }

    /** Dựng lại từ persistence. */
    public static TemplateVersion reconstitute(TemplateVersionId id, TemplateVersionNumber number,
                                               TemplateVersionStatus status, JrxmlChecksum checksum,
                                               StorageObjectKey storageKey,
                                               List<TemplateParameter> parameters,
                                               TemplateComplexity complexity, int subReportCount,
                                               Instant lastTestRenderAt, Instant createdAt) {
        return new TemplateVersion(id, number, status, checksum, storageKey, parameters,
                complexity, subReportCount, lastTestRenderAt, createdAt);
    }

    // ---- Behavior ----------------------------------------------------------
    void changeStatus(TemplateVersionStatus next) {
        if (!this.status.canTransitionTo(next)) {
            throw new IllegalStateException("Invalid version transition: " + this.status + " -> " + next);
        }
        this.status = next;
    }
    void assignPublishMetadata(TemplateComplexity complexity, int subReportCount) {
        this.complexity = Objects.requireNonNull(complexity, "complexity");
        if (subReportCount < 0) throw new IllegalArgumentException("subReportCount must be >= 0");
        this.subReportCount = subReportCount;
    }
    /** US-008: đánh dấu đã test render thành công tại {@code at}. */
    void markTestRendered(Instant at) {
        this.lastTestRenderAt = Objects.requireNonNull(at, "at");
    }

    // ---- Getters -----------------------------------------------------------
    public TemplateVersionId id() { return id; }
    public TemplateVersionNumber versionNumber() { return versionNumber; }
    public TemplateVersionStatus status() { return status; }
    public JrxmlChecksum checksum() { return checksum; }
    public StorageObjectKey storageKey() { return storageKey; }
    public List<TemplateParameter> parameters() { return Collections.unmodifiableList(parameters); }
    public TemplateComplexity complexity() { return complexity; }
    public int subReportCount() { return subReportCount; }
    public Instant lastTestRenderAt() { return lastTestRenderAt; }
    public boolean isTestRendered() { return lastTestRenderAt != null; }
    public Instant createdAt() { return createdAt; }

    private static List<TemplateParameter> copyAndValidate(List<TemplateParameter> params) {
        Objects.requireNonNull(params, "parameters");
        return List.copyOf(params);
    }
}
