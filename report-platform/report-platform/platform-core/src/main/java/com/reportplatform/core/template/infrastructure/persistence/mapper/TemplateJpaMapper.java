package com.reportplatform.core.template.infrastructure.persistence.mapper;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.ParameterType;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateComplexity;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateParameter;
import com.reportplatform.core.template.domain.model.TemplateStatus;
import com.reportplatform.core.template.domain.model.TemplateVersion;
import com.reportplatform.core.template.domain.model.TemplateVersionId;
import com.reportplatform.core.template.domain.model.TemplateVersionNumber;
import com.reportplatform.core.template.domain.model.TemplateVersionStatus;
import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateJpaEntity;
import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateParameterJpaEntity;
import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateVersionJpaEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class TemplateJpaMapper {
    private TemplateJpaMapper() {}

    public static TemplateJpaEntity toJpa(ReportTemplate t) {
        TemplateJpaEntity e = new TemplateJpaEntity();
        e.setId(t.id().value());
        e.setTenantId(t.tenantId().value());
        e.setTemplateCode(t.templateCode().value());
        e.setName(t.name());
        e.setDescription(t.description());
        e.setStatus(t.status().name());
        e.setOutputFormats(t.outputFormats().stream().map(Enum::name).collect(Collectors.joining(",")));

        List<TemplateVersionJpaEntity> versions = new ArrayList<>();
        for (TemplateVersion v : t.versions()) {
            TemplateVersionJpaEntity ve = new TemplateVersionJpaEntity();
            ve.setId(v.id().value());
            ve.setTemplate(e);
            ve.setVersionNumber(v.versionNumber().value());
            ve.setStatus(v.status().name());
            ve.setChecksum(v.checksum().value());
            ve.setStorageKey(v.storageKey().value());
            ve.setComplexity(v.complexity() == null ? null : v.complexity().name());
            ve.setSubReportCount(v.subReportCount());
            ve.setLastTestRenderAt(v.lastTestRenderAt());
            ve.setCreatedAt(v.createdAt());

            List<TemplateParameterJpaEntity> params = new ArrayList<>();
            List<TemplateParameter> src = v.parameters();
            for (int i = 0; i < src.size(); i++) {
                TemplateParameter p = src.get(i);
                TemplateParameterJpaEntity pe = new TemplateParameterJpaEntity();
                pe.setId(UUID.randomUUID());
                pe.setVersion(ve);
                pe.setOrderIndex(i);
                pe.setName(p.name());
                pe.setType(p.type().name());
                pe.setDescription(p.description());
                pe.setRequired(p.required());
                pe.setDefaultValueExpr(p.defaultValueExpr());
                params.add(pe);
            }
            ve.getParameters().clear();
            ve.getParameters().addAll(params);
            versions.add(ve);
        }
        e.getVersions().clear();
        e.getVersions().addAll(versions);
        return e;
    }

    public static ReportTemplate toDomain(TemplateJpaEntity e) {
        Set<OutputFormat> formats = (e.getOutputFormats() == null || e.getOutputFormats().isBlank())
                ? EnumSet.noneOf(OutputFormat.class)
                : Arrays.stream(e.getOutputFormats().split(","))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .map(OutputFormat::valueOf)
                    .collect(Collectors.toCollection(() -> EnumSet.noneOf(OutputFormat.class)));
        List<TemplateVersion> versions = e.getVersions().stream()
                .map(TemplateJpaMapper::toVersionDomain)
                .toList();
        return ReportTemplate.reconstitute(
                TemplateId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                TemplateCode.of(e.getTemplateCode()),
                e.getName(),
                e.getDescription(),
                TemplateStatus.valueOf(e.getStatus()),
                        formats,
                versions);
    }

    private static TemplateVersion toVersionDomain(TemplateVersionJpaEntity ve) {
        List<TemplateParameter> params = ve.getParameters().stream()
                .map(pe -> new TemplateParameter(
                        pe.getName(),
                        ParameterType.valueOf(pe.getType()),
                        pe.getDescription(),
                        Boolean.TRUE.equals(pe.getRequired()),
                        pe.getDefaultValueExpr()))
                .toList();
        TemplateComplexity complexity = ve.getComplexity() == null
                ? null
                : TemplateComplexity.valueOf(ve.getComplexity());
        return TemplateVersion.reconstitute(
                TemplateVersionId.of(ve.getId()),
                TemplateVersionNumber.of(ve.getVersionNumber()),
                TemplateVersionStatus.valueOf(ve.getStatus()),
                JrxmlChecksum.of(ve.getChecksum()),
                StorageObjectKey.of(ve.getStorageKey()),
                params,
                complexity,
                ve.getSubReportCount() == null ? 0 : ve.getSubReportCount(),
                ve.getLastTestRenderAt(),
                ve.getCreatedAt() != null ? ve.getCreatedAt() : Instant.now()
        );
    }
}