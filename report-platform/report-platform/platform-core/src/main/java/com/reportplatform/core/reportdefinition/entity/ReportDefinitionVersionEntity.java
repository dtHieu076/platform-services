package com.reportplatform.core.reportdefinition.entity;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.provider.ProviderRegistrationEntity;
import com.reportplatform.core.template.ReportTemplateEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_definition_version")
public class ReportDefinitionVersionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_definition_id", nullable = false)
    private ReportDefinitionEntity reportDefinition;

    @Column(name = "version_number", length = 16, nullable = false)
    private String versionNumber;

    @Column(name = "schema_json", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String schemaJson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private ReportTemplateEntity template;

    @Column(name = "channel_default", length = 8)
    @Enumerated(EnumType.STRING)
    private ChannelDefault channelDefault;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_registration_id")
    private ProviderRegistrationEntity providerRegistration;

    @Column(name = "default_output_format", length = 8, nullable = false)
    private String defaultOutputFormat;

    @Column(name = "result_ttl_seconds")
    private Integer resultTtlSeconds;

    // NEW: bổ sung theo logic-contracts.txt (BLOCKING gap #2) — cần cho
    // ChannelDecisionService.decide() Signal 2 (quyết định kênh xử lý) và
    // CreateReportDefinitionRequest (đầu vào khi tạo report definition).
    @Column(name = "template_complexity", length = 8)
    @Enumerated(EnumType.STRING)
    private TemplateComplexity templateComplexity;

    // NEW: cùng lý do như trên — Signal 2 cũng cần subReportCount > 3.
    // DEFAULT 0 ở mức DB (migration); ở entity level dùng @Builder.Default
    // để giá trị mặc định nhất quán khi build() mà không set field này.
    @Column(name = "sub_report_count", nullable = false)
    @Builder.Default
    private Integer subReportCount = 0;

    // Bổ sung thuộc tính lưu cấu hình phân phối mặc định
    @Column(name = "delivery_preference", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String deliveryPreference;

    @Column(name = "delivery_pipeline", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String deliveryPipeline; // Lưu mảng chuỗi xử lý hậu kỳ (Pipeline)

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private VersionStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    public enum ChannelDefault {
        SYNC, ASYNC
    }

    public enum TemplateComplexity {
        LOW, MEDIUM, HIGH
    }

    public enum VersionStatus {
        DRAFT, ACTIVE, DEPRECATED
    }
}