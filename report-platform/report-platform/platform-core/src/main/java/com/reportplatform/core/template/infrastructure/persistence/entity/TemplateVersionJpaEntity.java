package com.reportplatform.core.template.infrastructure.persistence.entity;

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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "report_template_version",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_tplver_template_number",
                columnNames = {"template_id", "version_number"}),
        indexes = {
                @Index(name = "idx_tplver_template", columnList = "template_id"),
                @Index(name = "idx_tplver_checksum", columnList = "checksum")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class TemplateVersionJpaEntity extends BaseJpaEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false)
    private TemplateJpaEntity template;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "checksum", nullable = false, length = 64)
    private String checksum;

    @Column(name = "storage_key", nullable = false, length = 1024)
    private String storageKey;

    @Column(name = "complexity", length = 16)
    private String complexity;

    @Column(name = "sub_report_count", nullable = false)
    private Integer subReportCount = 0;

    @Column(name = "last_test_render_at")
    private Instant lastTestRenderAt;   // nullable — US-008

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    private List<TemplateParameterJpaEntity> parameters = new ArrayList<>();
}
