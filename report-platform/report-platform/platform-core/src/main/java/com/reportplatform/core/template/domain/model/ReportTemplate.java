package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.event.TemplateReplacedEvent;
import com.reportplatform.core.template.domain.event.TemplateUploadedEvent;
import com.reportplatform.core.template.domain.exception.EmptyOutputFormatsException;
import com.reportplatform.core.template.domain.exception.EmptyTemplateParametersException;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Aggregate Root — ReportTemplate.
 *
 * <p>Invariant:
 * <ul>
 *   <li>{@code outputFormats} không rỗng.</li>
 *   <li>{@code parameters} không rỗng (JRXML luôn có ít nhất 1 param — nếu không parser return list rỗng thì reject).</li>
 *   <li>Storage key + checksum luôn cùng update (không mismatch).</li>
 *   <li>Chỉ replace được toàn bộ nội dung (upload lại) — KHÔNG edit từng phần.</li>
 * </ul>
 */
public final class ReportTemplate extends AggregateRoot {

    private final TemplateId id;
    private final TenantId tenantId;
    private final TemplateCode templateCode;
    private String name;
    private String description;
    private Set<OutputFormat> outputFormats;
    private JrxmlChecksum checksum;
    private StorageObjectKey storageKey;
    private List<TemplateParameter> parameters;   // extracted from JRXML

    private ReportTemplate(TemplateId id, TenantId tenantId, TemplateCode code, String name,
                           String description, Set<OutputFormat> outputFormats,
                           JrxmlChecksum checksum, StorageObjectKey storageKey,
                           List<TemplateParameter> parameters) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.templateCode = Objects.requireNonNull(code, "templateCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.outputFormats = copyAndValidateFormats(outputFormats);
        this.checksum = Objects.requireNonNull(checksum, "checksum");
        this.storageKey = Objects.requireNonNull(storageKey, "storageKey");
        this.parameters = copyAndValidateParameters(parameters);
    }

    /**
     * Tạo template mới với id do application layer sinh trước (để compute storage key).
     * Emit {@link TemplateUploadedEvent}.
     */
    public static ReportTemplate upload(TemplateId id, TenantId tenantId, TemplateCode code, String name,
                                        String description, Set<OutputFormat> outputFormats,
                                        JrxmlChecksum checksum, StorageObjectKey storageKey,
                                        List<TemplateParameter> parameters) {
        ReportTemplate t = new ReportTemplate(id, tenantId, code, name, description,
                outputFormats, checksum, storageKey, parameters);
        t.registerEvent(TemplateUploadedEvent.of(t.id, tenantId, code, checksum));
        return t;
    }

    public static ReportTemplate reconstitute(TemplateId id, TenantId tenantId, TemplateCode code,
                                              String name, String description,
                                              Set<OutputFormat> outputFormats,
                                              JrxmlChecksum checksum, StorageObjectKey storageKey,
                                              List<TemplateParameter> parameters) {
        return new ReportTemplate(id, tenantId, code, name, description, outputFormats,
                checksum, storageKey, parameters);
    }

    // ---- Behavior ----------------------------------------------------------

    /**
     * Replace nội dung JRXML (upload lại). Storage key thường được giữ nguyên
     * nếu ghi đè, hoặc thay đổi nếu strategy immutable.
     */
    public void replaceContent(JrxmlChecksum newChecksum, StorageObjectKey newKey,
                               List<TemplateParameter> newParameters) {
        this.checksum = Objects.requireNonNull(newChecksum, "newChecksum");
        this.storageKey = Objects.requireNonNull(newKey, "newKey");
        this.parameters = copyAndValidateParameters(newParameters);
        registerEvent(TemplateReplacedEvent.of(this.id, this.tenantId, newChecksum));
    }

    public void updateMetadata(String newName, String newDescription, Set<OutputFormat> newFormats) {
        this.name = requireNonBlank(newName, "name");
        this.description = newDescription;
        this.outputFormats = copyAndValidateFormats(newFormats);
    }

    // ---- Getters -----------------------------------------------------------

    public TemplateId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public TemplateCode templateCode() { return templateCode; }
    public String name() { return name; }
    public String description() { return description; }
    public Set<OutputFormat> outputFormats() { return Collections.unmodifiableSet(outputFormats); }
    public JrxmlChecksum checksum() { return checksum; }
    public StorageObjectKey storageKey() { return storageKey; }
    public List<TemplateParameter> parameters() { return Collections.unmodifiableList(parameters); }

    // ---- Helpers -----------------------------------------------------------

    private static Set<OutputFormat> copyAndValidateFormats(Set<OutputFormat> formats) {
        if (formats == null || formats.isEmpty()) {
            throw new EmptyOutputFormatsException();
        }
        return EnumSet.copyOf(formats);
    }

    private static List<TemplateParameter> copyAndValidateParameters(List<TemplateParameter> params) {
        if (params == null || params.isEmpty()) {
            throw new EmptyTemplateParametersException();
        }
        return List.copyOf(params);
    }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
