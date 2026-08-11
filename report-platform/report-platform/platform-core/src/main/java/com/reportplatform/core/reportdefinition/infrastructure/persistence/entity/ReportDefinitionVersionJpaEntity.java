package com.reportplatform.core.reportdefinition.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "report_definition_version",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reportdefver_def_number",
                columnNames = {"definition_id", "version_number"}),
        indexes = {
                @Index(name = "idx_reportdefver_definition", columnList = "definition_id"),
                @Index(name = "idx_reportdefver_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ReportDefinitionVersionJpaEntity extends BaseJpaEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "definition_id", nullable = false)
    private ReportDefinitionJpaEntity definition;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @Column(name = "template_checksum", nullable = false, length = 64)
    private String templateChecksum;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "channel_default", nullable = false, length = 8)
    private String channelDefault;

    @Column(name = "template_complexity", nullable = false, length = 8)
    private String templateComplexity;

    @Column(name = "provider_id")
    private UUID providerId;   // nullable — US-011 S4

    @Column(name = "supported_formats", nullable = false, length = 128)
    private String supportedFormats;   // CSV, VD "PDF,XLSX"

    @Column(name = "default_format", nullable = false, length = 16)
    private String defaultFormat;

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    private List<ParameterBindingJpaEntity> bindings = new ArrayList<>();
}
