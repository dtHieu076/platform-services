package com.reportplatform.core.reportdefinition.infrastructure.persistence.mapper;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersion;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import com.reportplatform.core.reportdefinition.domain.model.VersionNumber;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.entity.ParameterBindingJpaEntity;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.entity.ReportDefinitionJpaEntity;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.entity.ReportDefinitionVersionJpaEntity;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ReportDefinitionJpaMapper {
    private ReportDefinitionJpaMapper() {}

    public static ReportDefinitionJpaEntity toJpa(ReportDefinition d) {
        ReportDefinitionJpaEntity e = new ReportDefinitionJpaEntity();
        e.setId(d.id().value());
        e.setTenantId(d.tenantId().value());
        e.setReportCode(d.reportCode().value());
        e.setName(d.name());
        e.setDescription(d.description());

        List<ReportDefinitionVersionJpaEntity> versionEntities = new ArrayList<>();
        for (ReportDefinitionVersion v : d.versions()) {
            versionEntities.add(toJpaVersion(v, e));
        }
        e.getVersions().clear();
        e.getVersions().addAll(versionEntities);
        return e;
    }

    private static ReportDefinitionVersionJpaEntity toJpaVersion(ReportDefinitionVersion v,
                                                                  ReportDefinitionJpaEntity parent) {
        ReportDefinitionVersionJpaEntity ve = new ReportDefinitionVersionJpaEntity();
        ve.setId(v.id().value());
        ve.setDefinition(parent);
        ve.setVersionNumber(v.versionNumber().value());
        ve.setTemplateId(v.templateId());
        ve.setTemplateChecksum(v.templateChecksum());
        ve.setStatus(v.status().name());
        ve.setChannelDefault(v.channelDefault().name());
        ve.setTemplateComplexity(v.templateComplexity().name());

        List<ParameterBindingJpaEntity> bindings = new ArrayList<>();
        List<ParameterBinding> src = v.parameterBindings();
        for (int i = 0; i < src.size(); i++) {
            ParameterBinding b = src.get(i);
            ParameterBindingJpaEntity be = new ParameterBindingJpaEntity();
            be.setId(UUID.randomUUID());
            be.setVersion(ve);
            be.setOrderIndex(i);
            be.setJrxmlParamName(b.jrxmlParamName());
            be.setJsonPath(b.jsonPath());
            be.setRequired(b.required());
            bindings.add(be);
        }
        ve.getBindings().clear();
        ve.getBindings().addAll(bindings);
        return ve;
    }

    public static ReportDefinition toDomain(ReportDefinitionJpaEntity e) {
        List<ReportDefinitionVersion> versions = e.getVersions().stream()
                .map(ReportDefinitionJpaMapper::toDomainVersion)
                .toList();
        return ReportDefinition.reconstitute(
                ReportDefinitionId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                ReportCode.of(e.getReportCode()),
                e.getName(), e.getDescription(),
                new ArrayList<>(versions)
        );
    }

    private static ReportDefinitionVersion toDomainVersion(ReportDefinitionVersionJpaEntity ve) {
        List<ParameterBinding> bindings = ve.getBindings().stream()
                .map(be -> new ParameterBinding(be.getJrxmlParamName(), be.getJsonPath(),
                        Boolean.TRUE.equals(be.getRequired())))
                .toList();
        return ReportDefinitionVersion.reconstitute(
                ReportDefinitionVersionId.of(ve.getId()),
                VersionNumber.of(ve.getVersionNumber()),
                ve.getTemplateId(),
                ve.getTemplateChecksum(),
                VersionStatus.valueOf(ve.getStatus()),
                ChannelDefault.valueOf(ve.getChannelDefault()),
                TemplateComplexity.valueOf(ve.getTemplateComplexity()),
                bindings,
                ve.getCreatedAt()
        );
    }
}
