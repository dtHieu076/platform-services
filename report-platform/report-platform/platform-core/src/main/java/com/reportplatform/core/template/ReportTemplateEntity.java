package com.reportplatform.core.template;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_template")
public class ReportTemplateEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "file_storage_key", length = 512, nullable = false)
    private String fileStorageKey;

    @Column(name = "jrxml_checksum", length = 64, nullable = false)
    private String jrxmlChecksum;

    @Column(name = "compiled_cache_key", length = 512)
    private String compiledCacheKey;

    // Đổi import từ String[] sang java.util.List

    @Column(name = "output_formats_supported", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> outputFormatsSupported; 
}
