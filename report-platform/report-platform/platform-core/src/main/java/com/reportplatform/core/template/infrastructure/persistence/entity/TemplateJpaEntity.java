package com.reportplatform.core.template.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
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
        name = "report_template",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_template_tenant_code",
                columnNames = {"tenant_id", "template_code"}
        ),
        indexes = {
                @Index(name = "idx_template_tenant", columnList = "tenant_id"),
                @Index(name = "idx_template_checksum", columnList = "checksum")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class TemplateJpaEntity extends BaseJpaEntity {

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "template_code", nullable = false, length = 64)
    private String templateCode;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    /**
     * Comma-separated list of format names, VD "PDF,XLSX".
     * Đơn giản hơn tách bảng con — enum EnumSet nhỏ, không cần index.
     */
    @Column(name = "output_formats", nullable = false, length = 128)
    private String outputFormats;

    @Column(name = "checksum", nullable = false, length = 64)
    private String checksum;

    @Column(name = "storage_key", nullable = false, length = 1024)
    private String storageKey;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    private List<TemplateParameterJpaEntity> parameters = new ArrayList<>();
}
