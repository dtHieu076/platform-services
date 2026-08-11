package com.reportplatform.core.template.infrastructure.persistence.entity;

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
        name = "report_template_parameter",
        indexes = @Index(name = "idx_tplparam_version", columnList = "template_version_id")
)
@Getter
@Setter
@NoArgsConstructor
public class TemplateParameterJpaEntity extends BaseJpaEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_version_id", nullable = false)
    private TemplateVersionJpaEntity version;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "type", nullable = false, length = 16)
    private String type;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "required", nullable = false)
    private Boolean required;

    @Column(name = "default_value_expr", length = 1000)
    private String defaultValueExpr;
}
