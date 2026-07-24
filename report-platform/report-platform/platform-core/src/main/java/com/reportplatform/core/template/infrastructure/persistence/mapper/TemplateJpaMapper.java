package com.reportplatform.core.template.infrastructure.persistence.mapper;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.domain.model.ParameterType;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateParameter;
import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateJpaEntity;
import com.reportplatform.core.template.infrastructure.persistence.entity.TemplateParameterJpaEntity;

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
        e.setOutputFormats(t.outputFormats().stream()
                .map(Enum::name).collect(Collectors.joining(",")));
        e.setChecksum(t.checksum().value());
        e.setStorageKey(t.storageKey().value());

        List<TemplateParameterJpaEntity> params = new ArrayList<>();
        List<TemplateParameter> src = t.parameters();
        for (int i = 0; i < src.size(); i++) {
            TemplateParameter p = src.get(i);
            TemplateParameterJpaEntity pe = new TemplateParameterJpaEntity();
            pe.setId(UUID.randomUUID());
            pe.setTemplate(e);
            pe.setOrderIndex(i);
            pe.setName(p.name());
            pe.setType(p.type().name());
            pe.setDescription(p.description());
            pe.setRequired(p.required());
            pe.setDefaultValueExpr(p.defaultValueExpr());
            params.add(pe);
        }
        // Reset collection để orphan removal xoá bản cũ khi update.
        e.getParameters().clear();
        e.getParameters().addAll(params);
        return e;
    }

    public static ReportTemplate toDomain(TemplateJpaEntity e) {
        Set<OutputFormat> formats = e.getOutputFormats() == null || e.getOutputFormats().isBlank()
                ? EnumSet.noneOf(OutputFormat.class)
                : Arrays.stream(e.getOutputFormats().split(","))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .map(OutputFormat::valueOf)
                    .collect(Collectors.toCollection(() -> EnumSet.noneOf(OutputFormat.class)));

        List<TemplateParameter> parameters = e.getParameters().stream()
                .map(pe -> new TemplateParameter(
                        pe.getName(),
                        ParameterType.valueOf(pe.getType()),
                        pe.getDescription(),
                        Boolean.TRUE.equals(pe.getRequired()),
                        pe.getDefaultValueExpr()
                ))
                .toList();

        return ReportTemplate.reconstitute(
                TemplateId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                TemplateCode.of(e.getTemplateCode()),
                e.getName(),
                e.getDescription(),
                formats,
                JrxmlChecksum.of(e.getChecksum()),
                StorageObjectKey.of(e.getStorageKey()),
                parameters
        );
    }
}
