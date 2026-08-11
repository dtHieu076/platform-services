package com.reportplatform.core.reportdefinition.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "report_definition_parameter_binding",
        indexes = @Index(name = "idx_binding_version", columnList = "version_id")
)
@Getter
@Setter
@NoArgsConstructor
public class ParameterBindingJpaEntity extends BaseJpaEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private ReportDefinitionVersionJpaEntity version;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "jrxml_param_name", nullable = false, length = 128)
    private String jrxmlParamName;

    @Column(name = "json_path", length = 500)
    private String jsonPath;

    @Column(name = "required", nullable = false)
    private Boolean required;

    @Column(name = "declared_type", length = 16)
    private String declaredType;   // US-042 S4

    @Column(name = "deprecated_since_version")
    private Integer deprecatedSinceVersion;   // US-012 S3 — nullable
}
